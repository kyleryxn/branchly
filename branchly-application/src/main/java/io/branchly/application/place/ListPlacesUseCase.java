package io.branchly.application.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.port.PlaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Loads the whole gazetteer, keyed by ID, so callers can walk and format the hierarchy.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class ListPlacesUseCase {

    /** Place storage. */
    private final PlaceRepository places;

    /**
     * Loads every place.
     *
     * @return every place, by ID
     */
    @Transactional(readOnly = true)
    public Map<PlaceID, Place> handle() {
        return places.findAll().stream()
                .collect(Collectors.toMap(Place::id, Function.identity()));
    }

}
