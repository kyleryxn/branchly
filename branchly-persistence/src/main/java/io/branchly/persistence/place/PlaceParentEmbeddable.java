package io.branchly.persistence.place;

import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceParent;
import io.branchly.domain.place.YearRange;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * One row of the {@code place_parent} table: a place that contained another, for some years.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; application code uses fromDomain
class PlaceParentEmbeddable {

    private UUID parentId;
    private Integer yearFrom;
    private Integer yearTo;

    /**
     * Copies a domain parent link into a new row.
     *
     * @param parent the domain parent link
     * @return the row
     */
    static PlaceParentEmbeddable fromDomain(PlaceParent parent) {
        var row = new PlaceParentEmbeddable();
        row.parentId = parent.parentId().id();
        row.yearFrom = parent.years().from();
        row.yearTo = parent.years().to();

        return row;
    }

    /**
     * Rebuilds the domain parent link.
     *
     * @return the domain parent link
     */
    PlaceParent toDomain() {
        return new PlaceParent(new PlaceID(parentId), new YearRange(yearFrom, yearTo));
    }

}
