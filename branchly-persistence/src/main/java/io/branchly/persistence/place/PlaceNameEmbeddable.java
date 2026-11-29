package io.branchly.persistence.place;

import io.branchly.domain.place.PlaceName;
import io.branchly.domain.place.YearRange;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * One row of the {@code place_name} table: an alternate name of a place.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; application code uses fromDomain
class PlaceNameEmbeddable {

    private String name;
    private String language;
    private Integer yearFrom;
    private Integer yearTo;

    /**
     * Copies a domain name into a new row.
     *
     * @param name the domain name
     * @return the row
     */
    static PlaceNameEmbeddable fromDomain(PlaceName name) {
        var row = new PlaceNameEmbeddable();
        row.name = name.name();
        row.language = name.language();
        row.yearFrom = name.years().from();
        row.yearTo = name.years().to();

        return row;
    }

    /**
     * Rebuilds the domain name, running its validation again.
     *
     * @return the domain name
     */
    PlaceName toDomain() {
        return new PlaceName(name, language, new YearRange(yearFrom, yearTo));
    }

}
