package io.branchly.domain.place;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A place in the gazetteer: a village, island, county, country, or anything between. Places form a
 * hierarchy through their {@link PlaceParent parents}, and both the parents and the names can change over
 * the years, so the same place reads differently in 1820 and today. Format one with {@link PlaceUtil}.
 *
 * @param id             the place's identifier
 * @param type           what kind of place it is
 * @param primaryName    the name it goes by today, shown by default; has no years
 * @param alternateNames other names: other languages (no years), or former names (with years)
 * @param parents        the places that contained it; no two may cover the same year
 * @param geonameId      the place's ID in GeoNames when it was imported from there, otherwise {@code null}
 */
public record Place(PlaceID id, PlaceType type, PlaceName primaryName, List<PlaceName> alternateNames,
                    List<PlaceParent> parents, Long geonameId) {

    /**
     * Creates a place, checking its names and parents.
     *
     * @param id             the place's identifier
     * @param type           what kind of place it is
     * @param primaryName    today's name
     * @param alternateNames other names, or {@code null} for none
     * @param parents        the containing places, or {@code null} for none
     * @param geonameId      the GeoNames ID, or {@code null} if the place wasn't imported from GeoNames
     * @throws NullPointerException     if {@code id} is null
     * @throws IllegalArgumentException if the type or primary name is missing, the primary name has years,
     *                                  the place is its own parent, two parents cover the same year, or the
     *                                  GeoNames ID isn't positive
     */
    public Place {
        Objects.requireNonNull(id, "Place ID must not be null");

        if (geonameId != null && geonameId <= 0) {
            throw new IllegalArgumentException("A GeoNames ID must be positive, but was " + geonameId);
        }

        if (type == null) {
            throw new IllegalArgumentException("A place needs a type; use OTHER if none fits");
        }

        if (primaryName == null) {
            throw new IllegalArgumentException("A place needs a primary name");
        }

        if (primaryName.years().isBounded()) {
            throw new IllegalArgumentException(
                    "The primary name is today's name, so it has no years; add former names as alternate names");
        }

        alternateNames = alternateNames == null ? List.of() : List.copyOf(alternateNames);
        parents = parents == null ? List.of() : List.copyOf(parents);

        for (int i = 0; i < parents.size(); i++) {
            PlaceParent parent = parents.get(i);

            if (parent.parentId().equals(id)) {
                throw new IllegalArgumentException("A place can't be its own parent");
            }

            for (int j = i + 1; j < parents.size(); j++) {
                if (parent.years().overlaps(parents.get(j).years())) {
                    throw new IllegalArgumentException(
                            "Two parents of " + primaryName.name() + " cover the same years; give each its own years");
                }
            }
        }
    }

    /**
     * Creates a place that didn't come from GeoNames.
     *
     * @param id             the place's identifier
     * @param type           what kind of place it is
     * @param primaryName    today's name
     * @param alternateNames other names, or {@code null} for none
     * @param parents        the containing places, or {@code null} for none
     * @throws NullPointerException     if {@code id} is null
     * @throws IllegalArgumentException if the place is invalid; see the canonical constructor
     */
    public Place(PlaceID id, PlaceType type, PlaceName primaryName, List<PlaceName> alternateNames,
                 List<PlaceParent> parents) {
        this(id, type, primaryName, alternateNames, parents, null);
    }

    /**
     * Copies this place with a GeoNames ID, to link a hand-entered place to GeoNames.
     *
     * @param newGeonameId the GeoNames ID
     * @return the linked copy
     * @throws IllegalArgumentException if {@code newGeonameId} isn't positive
     */
    public Place withGeonameId(long newGeonameId) {
        return new Place(id, type, primaryName, alternateNames, parents, newGeonameId);
    }

    /**
     * Gets the place's name in a given year: a former name whose years include it, otherwise the primary name.
     *
     * @param year the year, or {@code null} for today
     * @return the name to show
     */
    public String nameAt(Integer year) {
        if (year == null) {
            return primaryName.name();
        }

        return alternateNames.stream()
                .filter(name -> name.years().isBounded() && name.years().contains(year))
                .map(PlaceName::name)
                .findFirst()
                .orElse(primaryName.name());
    }

    /**
     * Gets the place that contained this one in a given year.
     *
     * @param year the year, or {@code null} for today
     * @return the parent's ID, or empty if no parent covers that year
     */
    public Optional<PlaceID> parentAt(Integer year) {
        return parents.stream()
                .filter(parent -> year == null ? parent.years().isCurrent() : parent.years().contains(year))
                .map(PlaceParent::parentId)
                .findFirst();
    }

    /**
     * Checks whether any of the place's names contains the search text, ignoring case and accents, so
     * {@code "sibiu"} finds Sibiu and {@code "hermann"} finds it through its German name.
     *
     * @param query the search text
     * @return {@code true} if a name contains it; always {@code true} for blank text
     */
    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }

        String wanted = fold(query.trim());

        return Stream.concat(Stream.of(primaryName), alternateNames.stream())
                .anyMatch(name -> fold(name.name()).contains(wanted));
    }

    /**
     * Lowercases text and strips its accents, for comparing names.
     *
     * @param text the text
     * @return the text without accents, in lower case
     */
    public static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

}
