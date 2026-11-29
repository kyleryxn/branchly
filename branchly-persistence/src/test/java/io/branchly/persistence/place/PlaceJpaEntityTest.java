package io.branchly.persistence.place;

import io.branchly.domain.place.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link PlaceJpaEntity}'s conversion to and from the domain {@link Place}.
 */
@Tag("placeJpaEntityTests")
class PlaceJpaEntityTest {

    /**
     * Every name and parent survives the trip, in order, with its language and years, and so does the
     * GeoNames ID.
     */
    @Test
    void givenPlaceWithNamesAndParents_whenConvertingToEntityAndBack_thenPlaceIsUnchanged() {
        // Given
        var place = new Place(PlaceID.newId(), PlaceType.CITY,
                new PlaceName("Sibiu", "ro", null),
                List.of(new PlaceName("Hermannstadt", "de", null),
                        new PlaceName("Nagyszeben", "hu", new YearRange(1867, 1919))),
                List.of(new PlaceParent(PlaceID.newId(), new YearRange(null, 1919)),
                        new PlaceParent(PlaceID.newId(), new YearRange(1920, null))),
                667268L);

        // When
        Place roundTripped = PlaceJpaEntity.fromDomain(place).toDomain();

        // Then
        assertEquals(place, roundTripped);
    }

    /**
     * A place with no language, alternate names, or parents comes back the same, with empty lists.
     */
    @Test
    void givenPlaceWithOnlyAName_whenConvertingToEntityAndBack_thenPlaceIsUnchanged() {
        // Given
        var place = new Place(PlaceID.newId(), PlaceType.COUNTRY, new PlaceName("Greece", null, null), null, null);

        // When
        Place roundTripped = PlaceJpaEntity.fromDomain(place).toDomain();

        // Then
        assertEquals(place, roundTripped);
    }

}
