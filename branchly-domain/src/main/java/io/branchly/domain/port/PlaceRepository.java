package io.branchly.domain.port;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;

import java.util.List;
import java.util.Optional;

/**
 * Storage port for {@link Place} records. Defined in the domain and implemented by the persistence module.
 */
public interface PlaceRepository {

    /**
     * Finds a place by its ID.
     *
     * @param placeId the place's identifier
     * @return the place, or empty if none exists
     */
    Optional<Place> findById(PlaceID placeId);

    /**
     * Finds the place imported from a GeoNames entry.
     *
     * @param geonameId the GeoNames ID
     * @return the place, or empty if that entry hasn't been imported
     */
    Optional<Place> findByGeonameId(long geonameId);

    /**
     * Lists every place.
     *
     * @return all places, in no particular order
     */
    List<Place> findAll();

    /**
     * Inserts or replaces a place, including its names and parents.
     *
     * @param place the place to save
     * @return the saved place
     */
    Place save(Place place);

}
