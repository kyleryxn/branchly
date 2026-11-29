package io.branchly.api.place;

import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceParent;
import io.branchly.domain.place.YearRange;

import java.util.UUID;

/**
 * JSON form of a parent link in request bodies.
 *
 * @param parentId the containing place
 * @param fromYear the first year it contained the place, or {@code null}
 * @param toYear   the last year it contained the place, or {@code null} if it still does
 */
public record PlaceParentRequest(UUID parentId, Integer fromYear, Integer toYear) {

    /**
     * Converts the request to a domain parent link.
     *
     * @return the parent link
     * @throws IllegalArgumentException if the parent is missing or the years are reversed
     */
    PlaceParent toDomain() {
        if (parentId == null) {
            throw new IllegalArgumentException("A parent place must be given");
        }

        return new PlaceParent(new PlaceID(parentId), new YearRange(fromYear, toYear));
    }

}
