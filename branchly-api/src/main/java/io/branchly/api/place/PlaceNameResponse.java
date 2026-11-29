package io.branchly.api.place;

import io.branchly.domain.place.PlaceName;

/**
 * JSON form of a place name in response bodies. Unknown parts are left out of the JSON.
 *
 * @param name     the name
 * @param language its language tag, or {@code null} if unknown
 * @param fromYear the first year it was used, or {@code null}
 * @param toYear   the last year it was used, or {@code null}
 */
public record PlaceNameResponse(String name, String language, Integer fromYear, Integer toYear) {

    /**
     * Builds the response form of a name.
     *
     * @param name the domain name
     * @return the response DTO
     */
    static PlaceNameResponse from(PlaceName name) {
        return new PlaceNameResponse(name.name(), name.language(), name.years().from(), name.years().to());
    }

}
