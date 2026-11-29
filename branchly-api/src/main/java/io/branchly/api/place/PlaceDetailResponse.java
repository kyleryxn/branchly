package io.branchly.api.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceType;
import io.branchly.domain.place.PlaceUtil;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Everything about one place, for viewing or editing it.
 *
 * @param id             the place's ID
 * @param type           what kind of place it is
 * @param primaryName    today's name
 * @param alternateNames other names, in other languages or from other years
 * @param parents        the places that contained it, with their years
 * @param formatted      the place as it reads today, smallest first
 * @param geonameId      the place's GeoNames ID if it was imported from there, otherwise {@code null}
 */
public record PlaceDetailResponse(
        UUID id,
        PlaceType type,
        PlaceNameResponse primaryName,
        List<PlaceNameResponse> alternateNames,
        List<PlaceParentResponse> parents,
        String formatted,
        Long geonameId
) {

    /**
     * Builds the details of a place.
     *
     * @param place  the place
     * @param places every place, by ID, to format it and its parents with
     * @return the response DTO
     */
    static PlaceDetailResponse from(Place place, Map<PlaceID, Place> places) {
        return new PlaceDetailResponse(
                place.id().id(),
                place.type(),
                PlaceNameResponse.from(place.primaryName()),
                place.alternateNames().stream().map(PlaceNameResponse::from).toList(),
                place.parents().stream().map(parent -> PlaceParentResponse.from(parent, places)).toList(),
                PlaceUtil.format(place, null, places),
                place.geonameId());
    }

}
