package io.branchly.api.place;

import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceParent;
import io.branchly.domain.place.PlaceUtil;

import java.util.Map;
import java.util.UUID;

/**
 * JSON form of a parent link in response bodies.
 *
 * @param parentId   the containing place
 * @param parentName the containing place as it reads today, so a client can show it without another request
 * @param fromYear   the first year it contained the place, or {@code null}
 * @param toYear     the last year it contained the place, or {@code null} if it still does
 */
public record PlaceParentResponse(UUID parentId, String parentName, Integer fromYear, Integer toYear) {

    /**
     * Builds the response form of a parent link.
     *
     * @param parent the domain parent link
     * @param places every place, by ID, to format the parent with
     * @return the response DTO
     */
    static PlaceParentResponse from(PlaceParent parent, Map<PlaceID, Place> places) {
        return new PlaceParentResponse(
                parent.parentId().id(),
                PlaceUtil.format(places.get(parent.parentId()), null, places),
                parent.years().from(),
                parent.years().to());
    }

}
