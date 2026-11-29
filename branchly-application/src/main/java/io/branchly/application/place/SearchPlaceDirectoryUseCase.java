package io.branchly.application.place;

import io.branchly.domain.place.DirectoryPlace;
import io.branchly.domain.place.Place;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceDirectoryException;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Searches the outside place directory, leaving out places already imported, since the gazetteer search
 * already finds those.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class SearchPlaceDirectoryUseCase {

    /** Place storage, to tell which directory places are already imported. */
    private final PlaceRepository places;

    /** The outside directory. */
    private final PlaceDirectory directory;

    /**
     * Searches the directory.
     *
     * @param query      the text to search for
     * @param historical {@code true} to search by any name, old or current, including former places, for a place
     *                   as recorded; these are only offered as text, so imported places aren't left out
     * @return the matches, best first; present-day ones not yet in the gazetteer
     * @throws IllegalArgumentException if the query is blank
     * @throws PlaceDirectoryException  if the directory can't answer
     */
    @Transactional(readOnly = true)
    public List<DirectoryPlace> handle(String query, boolean historical) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Enter something to search for");
        }

        if (historical) {
            return directory.searchHistorical(query.trim());
        }

        Set<Long> imported = places.findAll().stream()
                .map(Place::geonameId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return directory.search(query.trim()).stream()
                .filter(found -> !imported.contains(found.geonameId()))
                .toList();
    }

}
