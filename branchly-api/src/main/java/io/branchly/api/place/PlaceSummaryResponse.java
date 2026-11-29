package io.branchly.api.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceType;
import io.branchly.domain.place.PlaceUtil;

import java.util.Map;
import java.util.UUID;

/**
 * One place in a list or search result.
 *
 * @param id        the place's ID
 * @param type      what kind of place it is
 * @param name      its primary name
 * @param formatted the place as it reads today, smallest first
 */
public record PlaceSummaryResponse(UUID id, PlaceType type, String name, String formatted) {

    /**
     * Builds the summary of a place.
     *
     * @param place  the place
     * @param places every place, by ID, to format it with
     * @return the response DTO
     */
    static PlaceSummaryResponse from(Place place, Map<PlaceID, Place> places) {
        return new PlaceSummaryResponse(place.id().id(), place.type(), place.primaryName().name(),
                PlaceUtil.format(place, null, places));
    }

}
