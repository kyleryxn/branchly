package io.branchly.application.place;

import io.branchly.domain.place.PlaceID;

/** Thrown when a parent link would make a place contain itself. The API maps it to {@code 409 Conflict}. */
public class PlaceCycleException extends RuntimeException {

    /**
     * Creates the exception for a parent link that would close a cycle.
     *
     * @param placeId  the place being saved
     * @param parentId the proposed parent, which already lies inside {@code placeId}
     */
    public PlaceCycleException(PlaceID placeId, PlaceID parentId) {
        super("Place " + parentId.id() + " already lies inside " + placeId.id() + ", so it can't also contain it");
    }

}
