package io.branchly.application.place;

import io.branchly.domain.place.*;
import io.branchly.domain.port.PlaceDirectory;
import io.branchly.domain.port.PlaceDirectoryException;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Imports a place from the outside directory into the gazetteer, with the larger places it lies in.
 *
 * <p>The chain is walked from the largest place down. Each level is reused if it's already imported, or
 * linked if a hand-entered place with the same name and type sits in the same spot; otherwise it's added,
 * inside the level above it. So importing Menites after Andros only adds Menites. Only the place itself
 * gets its other-language names; the larger places get just their names, to keep imports small.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class ImportPlaceUseCase {

    /** Place storage. */
    private final PlaceRepository places;

    /** The outside directory. */
    private final PlaceDirectory directory;

    /**
     * Imports a place, or returns it if it's already imported.
     *
     * @param geonameId the place's ID in the directory
     * @return the place in the gazetteer
     * @throws PlaceDirectoryException if the directory can't answer
     */
    @Transactional
    public Place handle(long geonameId) {
        Optional<Place> existing = places.findByGeonameId(geonameId);

        if (existing.isPresent()) {
            return existing.get();
        }

        DirectoryLookup lookup = directory.lookup(geonameId);
        List<Place> all = places.findAll();
        PlaceID parentId = null;
        Place current = null;

        for (DirectoryPlace level : lookup.chain()) {
            boolean isTarget = level == lookup.place();
            current = findOrAdd(level, parentId, isTarget ? lookup.alternateNames() : List.of(), all);
            parentId = current.id();
        }

        return current;
    }

    /**
     * Finds one level of the chain in the gazetteer, linking or adding it as needed.
     *
     * @param level          the directory place
     * @param parentId       the level above it in the gazetteer, or {@code null} for the top
     * @param alternateNames other names to give it if it's added
     * @param all            every place in the gazetteer before this import started
     * @return the place in the gazetteer
     */
    private Place findOrAdd(DirectoryPlace level, PlaceID parentId, List<PlaceName> alternateNames, List<Place> all) {
        Optional<Place> imported = places.findByGeonameId(level.geonameId());

        if (imported.isPresent()) {
            return imported.get();
        }

        Optional<Place> handEntered = all.stream()
                .filter(place -> place.geonameId() == null)
                .filter(place -> place.type() == level.type())
                .filter(place -> Place.fold(place.primaryName().name()).equals(Place.fold(level.name())))
                .filter(place -> place.parentAt(null).equals(Optional.ofNullable(parentId)))
                .findFirst();

        if (handEntered.isPresent()) {
            return places.save(handEntered.get().withGeonameId(level.geonameId()));
        }

        List<PlaceParent> parents = parentId == null ? List.of() : List.of(new PlaceParent(parentId, YearRange.ALWAYS));
        List<PlaceName> otherNames = alternateNames.stream()
                .filter(name -> !Place.fold(name.name()).equals(Place.fold(level.name())))
                .toList();

        return places.save(new Place(PlaceID.newId(), level.type(), new PlaceName(level.name(), null, null),
                otherNames, parents, level.geonameId()));
    }

}
