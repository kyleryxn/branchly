package io.branchly.geonames;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.branchly.domain.place.DirectoryLookup;
import io.branchly.domain.place.DirectoryPlace;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.PlaceType;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceDirectoryException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * {@link PlaceDirectory} backed by the GeoNames web services. Every request needs a GeoNames username with
 * the free web services turned on; the free tier allows 1,000 requests an hour.
 *
 * <p>Searching costs one request. Looking a place up costs two: its hierarchy, then its other names.
 */
public class GeoNamesPlaceDirectory implements PlaceDirectory {

    /** How many search results to ask for; some are dropped, such as mountains. */
    private static final int MAX_ROWS = 10;

    /** The feature classes worth searching: divisions, populated places, regions, and islands. */
    private static final List<String> FEATURE_CLASSES = List.of("A", "P", "L", "T");

    /**
     * The "languages" GeoNames uses for things that aren't names: web links, postal codes, airport and other
     * codes, and abbreviations.
     */
    private static final Set<String> NOT_NAMES = Set.of(
            "link", "post", "iata", "icao", "faac", "abbr", "tcid", "unlc", "wkdt", "phon", "piny");

    /** Calls GeoNames, with its base URL set. */
    private final RestClient http;

    /** Reads GeoNames' JSON. */
    private final Gson gson = new Gson();

    /** The GeoNames account the requests are made as, or blank if it isn't set up. */
    private final String username;

    /**
     * Creates the directory.
     *
     * @param http     a client whose base URL is GeoNames', such as {@code https://secure.geonames.org}
     * @param username the GeoNames username, or blank if GeoNames isn't set up
     */
    public GeoNamesPlaceDirectory(RestClient http, String username) {
        this.http = Objects.requireNonNull(http, "RestClient must not be null");
        this.username = username == null ? "" : username.trim();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DirectoryPlace> search(String query) {
        GeoNamesList found = get(GeoNamesList.class, uri -> searchUri(uri, query));

        return found.entries().stream()
                .flatMap(entry -> GeoNamesFeature.searchable(entry.fcl(), entry.fcode(), entry.population())
                        .map(type -> toDirectoryPlace(entry, type))
                        .stream())
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DirectoryPlace> searchHistorical(String query) {
        GeoNamesList found = get(GeoNamesList.class, uri -> searchUri(uri, query).queryParam("style", "FULL"));

        return found.entries().stream()
                .flatMap(entry -> GeoNamesFeature.searchable(entry.fcl(), entry.fcode(), entry.population())
                        .map(type -> toDirectoryPlace(entry, type).withMatchedName(matchedName(entry, query)))
                        .stream())
                .toList();
    }

    /**
     * Adds a search's path and parameters: the text, which must be in one of a place's names, how many
     * results to return, and which feature classes are places.
     *
     * @param uri   the request's URI
     * @param query the text to search for
     * @return the URI, for chaining
     */
    private static UriBuilder searchUri(UriBuilder uri, String query) {
        uri.path("/searchJSON")
                .queryParam("q", query)
                .queryParam("isNameRequired", true)
                .queryParam("maxRows", MAX_ROWS);
        FEATURE_CLASSES.forEach(featureClass -> uri.queryParam("featureClass", featureClass));
        return uri;
    }

    /**
     * Finds which of an entry's names a search matched: its own name if that holds the text, otherwise the
     * other name that matches best: exactly, then from its start, then anywhere, with historic names first
     * among equals.
     *
     * @param entry the entry, with its other names
     * @param query the text searched for
     * @return the matching name; the entry's own name if none of its names holds the text
     */
    private static String matchedName(GeoName entry, String query) {
        String wanted = Place.fold(query.trim());

        if (Place.fold(entry.name()).contains(wanted)) {
            return entry.name();
        }

        Comparator<GeoNamesAlternateName> best = Comparator
                .comparingInt((GeoNamesAlternateName alternate) -> matchRank(Place.fold(alternate.name()), wanted))
                .thenComparing(alternate -> !Boolean.TRUE.equals(alternate.isHistoric()));

        return Optional.ofNullable(entry.alternateNames()).orElse(List.of()).stream()
                .filter(GeoNamesPlaceDirectory::isName)
                .filter(alternate -> Place.fold(alternate.name()).contains(wanted))
                .min(best)
                .map(GeoNamesAlternateName::name)
                .orElse(entry.name());
    }

    /**
     * Ranks how well a name matches the searched text; lower is better.
     *
     * @param name   the name, folded
     * @param wanted the searched text, folded
     * @return 0 for the same text, 1 for a name starting with it, 2 otherwise
     */
    private static int matchRank(String name, String wanted) {
        if (name.equals(wanted)) {
            return 0;
        }

        if (name.startsWith(wanted)) {
            return 1;
        }

        return 2;
    }

    /**
     * Tells whether an alternate name is a name, rather than a web link, postal code, or other code.
     *
     * @param alternate the alternate name
     * @return whether it's a name
     */
    private static boolean isName(GeoNamesAlternateName alternate) {
        if (alternate.name() == null || alternate.name().isBlank() || alternate.name().startsWith("http")) {
            return false;
        }

        return alternate.lang() == null || !NOT_NAMES.contains(alternate.lang().toLowerCase(Locale.ROOT));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DirectoryLookup lookup(long geonameId) {
        GeoNamesList hierarchy = get(GeoNamesList.class,
                uri -> uri.path("/hierarchyJSON").queryParam("geonameId", geonameId));

        List<DirectoryPlace> chain = new ArrayList<>();

        for (GeoName entry : hierarchy.entries()) {
            GeoNamesFeature.inHierarchy(entry.geonameId(), entry.fcl(), entry.fcode(), entry.population())
                    .ifPresent(type -> chain.add(toDirectoryPlace(entry, type)));
        }

        if (chain.isEmpty() || chain.getLast().geonameId() != geonameId) {
            throw new PlaceDirectoryException("GeoNames has no place " + geonameId + ".");
        }

        GeoName details = get(GeoName.class, uri -> uri.path("/getJSON").queryParam("geonameId", geonameId));

        return new DirectoryLookup(chain, otherNames(details));
    }

    /**
     * Calls one GeoNames service and reads its answer, turning every failure into a
     * {@link PlaceDirectoryException} the user can read.
     *
     * @param type the class to read the answer into
     * @param uri  adds the service's path and parameters; the username is added here
     * @param <T>  the answer's type
     * @return the answer
     * @throws PlaceDirectoryException if GeoNames isn't set up, can't be reached, or refuses the request
     */
    private <T extends GeoNamesAnswer> T get(Class<T> type, Function<UriBuilder, UriBuilder> uri) {
        if (username.isEmpty()) {
            throw new PlaceDirectoryException(
                    "GeoNames isn't set up. Set GEONAMES_USERNAME to your GeoNames username and restart the backend.");
        }

        String body;

        try {
            body = http.get()
                    .uri(builder -> uri.apply(builder).queryParam("username", username).build())
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new PlaceDirectoryException("Couldn't reach GeoNames. Try again in a moment.", ex);
        }

        T answer;

        try {
            answer = gson.fromJson(body, type);
        } catch (JsonParseException ex) {
            throw new PlaceDirectoryException("GeoNames sent an answer that couldn't be read. Try again later.", ex);
        }

        if (answer == null) {
            throw new PlaceDirectoryException("GeoNames sent an empty answer. Try again in a moment.");
        }

        if (answer.status() != null) {
            throw new PlaceDirectoryException("GeoNames refused the request: " + answer.status().message());
        }

        return answer;
    }

    /**
     * Converts a GeoNames entry into a directory place.
     *
     * @param entry the entry
     * @param type  its place type
     * @return the directory place, formatted with its first-level division and country
     */
    private static DirectoryPlace toDirectoryPlace(GeoName entry, PlaceType type) {
        List<String> parts = new ArrayList<>();

        Stream.of(entry.name(), entry.adminName1(), entry.countryName())
                .filter(part -> part != null && !part.isBlank())
                .filter(part -> parts.isEmpty() || !parts.getLast().equalsIgnoreCase(part))
                .forEach(parts::add);

        return new DirectoryPlace(entry.geonameId(), entry.name(), type, String.join(", ", parts));
    }

    /**
     * Picks a place's names in other languages: only those with a real language code, leaving out web links,
     * postal codes, abbreviations, colloquial and historic names, and repeats.
     *
     * @param details the place's full GeoNames entry
     * @return the other names, in GeoNames' order
     */
    private static List<PlaceName> otherNames(GeoName details) {
        Map<String, PlaceName> names = new LinkedHashMap<>();

        for (GeoNamesAlternateName alternate : Optional.ofNullable(details.alternateNames()).orElse(List.of())) {
            if (Boolean.TRUE.equals(alternate.isHistoric()) || Boolean.TRUE.equals(alternate.isColloquial())) {
                continue;
            }

            toPlaceName(alternate).ifPresent(name ->
                    names.putIfAbsent(Place.fold(name.name()) + "|" + name.language().toLowerCase(), name));
        }

        return List.copyOf(names.values());
    }

    /**
     * Converts one GeoNames alternate name, if it's a name in a language.
     *
     * @param alternate the alternate name
     * @return the place name, or empty if its "language" isn't a language code or the name is unusable
     */
    private static Optional<PlaceName> toPlaceName(GeoNamesAlternateName alternate) {
        if (alternate.lang() == null || alternate.lang().isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(new PlaceName(alternate.name(), alternate.lang(), null));
        } catch (IllegalArgumentException ex) {
            return Optional.empty(); // "link", "post", "iata", and other non-language codes, or a blank name
        }
    }

    /** Any GeoNames answer; failures come back as a {@code status} instead of the usual fields. */
    interface GeoNamesAnswer {

        /** {@return the failure, or {@code null} if the request worked} */
        GeoNamesStatus status();
    }

    /**
     * A failed request's reason.
     *
     * @param message what went wrong, such as an account without web services turned on
     * @param value   GeoNames' error code
     */
    record GeoNamesStatus(String message, Integer value) {
    }

    /**
     * The answer of {@code searchJSON} and {@code hierarchyJSON}: a list of entries.
     *
     * @param geonames the entries, or {@code null} on failure
     * @param status   the failure, or {@code null}
     */
    record GeoNamesList(List<GeoName> geonames, GeoNamesStatus status) implements GeoNamesAnswer {

        /** {@return the entries, empty if there were none} */
        List<GeoName> entries() {
            return geonames == null ? List.of() : geonames;
        }
    }

    /**
     * One GeoNames entry, as returned by every service. Only {@code getJSON} and a {@code FULL} search fill in
     * the alternate names.
     *
     * @param geonameId      the entry's ID
     * @param name           its name
     * @param fcl            its feature class, such as {@code P}
     * @param fcode          its feature code, such as {@code PPL}
     * @param population     its population, or {@code null}
     * @param adminName1     its first-level division, such as "South Aegean"
     * @param countryName    its country
     * @param alternateNames its other names, or {@code null}
     * @param status         the failure, or {@code null}
     */
    record GeoName(long geonameId, String name, String fcl, String fcode, Long population, String adminName1,
                   String countryName, List<GeoNamesAlternateName> alternateNames, GeoNamesStatus status)
            implements GeoNamesAnswer {
    }

    /**
     * One of an entry's other names.
     *
     * @param name        the name
     * @param lang        its language code, or a pseudo-code such as {@code link} or {@code post}
     * @param isHistoric  whether it's a name no longer used
     * @param isColloquial whether it's an informal name
     */
    record GeoNamesAlternateName(String name, String lang, Boolean isHistoric, Boolean isColloquial) {
    }

}
