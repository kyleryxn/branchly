package io.branchly.application.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceParent;
import io.branchly.domain.place.PlaceUtil;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Adds a place to the gazetteer, or replaces one, after checking its parents.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class SavePlaceUseCase {

    /** Place storage. */
    private final PlaceRepository places;

    /**
     * Saves a place. A command without an ID adds a new place; one with an ID replaces that place,
     * including all of its names and parents. A replaced place keeps its GeoNames ID.
     *
     * @param command the place's details
     * @return the saved place
     * @throws NoSuchElementException   if the command names a place that doesn't exist
     * @throws IllegalArgumentException if a parent doesn't exist, or the place itself is invalid
     * @throws PlaceCycleException      if a parent already lies inside the place
     */
    @Transactional
    public Place handle(SavePlaceCommand command) {
        Map<PlaceID, Place> all = places.findAll().stream()
                .collect(Collectors.toMap(Place::id, Function.identity()));

        PlaceID id = command.placeId() == null ? PlaceID.newId() : command.placeId();

        if (command.placeId() != null && !all.containsKey(id)) {
            throw new NoSuchElementException("Place " + id.id() + " not found.");
        }

        // Editing a place doesn't unlink it from GeoNames.
        Long geonameId = command.placeId() == null ? null : all.get(id).geonameId();
        Place place = new Place(id, command.type(), command.primaryName(), command.alternateNames(),
                command.parents(), geonameId);

        for (PlaceParent parent : place.parents()) {
            if (!all.containsKey(parent.parentId())) {
                throw new IllegalArgumentException("Parent place " + parent.parentId().id() + " not found.");
            }

            if (PlaceUtil.isWithin(parent.parentId(), id, all)) {
                throw new PlaceCycleException(id, parent.parentId());
            }
        }

        return places.save(place);
    }

}
