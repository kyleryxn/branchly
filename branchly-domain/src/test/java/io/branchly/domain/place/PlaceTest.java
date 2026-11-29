package io.branchly.domain.place;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Place}: its checks, and its names and parents over time.
 */
@Tag("placeTests")
class PlaceTest {

    /** Romania, Sibiu's parent from 1920. */
    private static final PlaceID ROMANIA = PlaceID.newId();

    /** The Kingdom of Hungary, Sibiu's parent until 1919. */
    private static final PlaceID HUNGARY = PlaceID.newId();

    /** Sibiu, with its German and Hungarian names, and a parent that changed in 1920. */
    private static final Place SIBIU = new Place(PlaceID.newId(), PlaceType.CITY,
            new PlaceName("Sibiu", "ro", null),
            List.of(new PlaceName("Hermannstadt", "de", null), new PlaceName("Nagyszeben", "hu", null)),
            List.of(new PlaceParent(HUNGARY, new YearRange(null, 1919)),
                    new PlaceParent(ROMANIA, new YearRange(1920, null))));

    /** Oslo, which was called Kristiania from 1877 to 1924. */
    private static final Place OSLO = new Place(PlaceID.newId(), PlaceType.CITY,
            new PlaceName("Oslo", "no", null),
            List.of(new PlaceName("Kristiania", "no", new YearRange(1877, 1924))),
            List.of());

    /**
     * Today's name has no years; a former name belongs in the alternates.
     */
    @Test
    void givenPrimaryNameWithYears_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var primary = new PlaceName("Kristiania", "no", new YearRange(1877, 1924));

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> new Place(PlaceID.newId(), PlaceType.CITY, primary, null, null));
    }

    /**
     * A place needs a type and a primary name.
     */
    @Test
    void givenMissingTypeOrPrimaryName_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var name = new PlaceName("Andros", "el", null);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new Place(PlaceID.newId(), null, name, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Place(PlaceID.newId(), PlaceType.ISLAND, null, null, null));
    }

    /**
     * A place can't contain itself.
     */
    @Test
    void givenPlaceAsItsOwnParent_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var id = PlaceID.newId();
        var parents = List.of(new PlaceParent(id, null));

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> new Place(id, PlaceType.ISLAND, new PlaceName("Andros", "el", null), null, parents));
    }

    /**
     * Two parents for the same year would make the place's hierarchy ambiguous. {@code NULL} means an open end.
     *
     * @param fromA the first parent's start
     * @param toA   the first parent's end
     * @param fromB the second parent's start
     * @param toB   the second parent's end
     */
    @ParameterizedTest(name = "{0}–{1} and {2}–{3}")
    @CsvSource(value = {
            "NULL, NULL, 1833, NULL",
            "NULL, 1833, 1833, NULL",
            "1900, 1950, 1920, 1930"
    }, nullValues = "NULL")
    void givenParentsWithOverlappingYears_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown(
            Integer fromA, Integer toA, Integer fromB, Integer toB) {
        // Given
        var parents = List.of(new PlaceParent(PlaceID.newId(), new YearRange(fromA, toA)),
                new PlaceParent(PlaceID.newId(), new YearRange(fromB, toB)));

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> new Place(PlaceID.newId(), PlaceType.ISLAND, new PlaceName("Andros", "el", null), null,
                        parents));
    }

    /**
     * A former name shows in its years; otherwise, including for other-language names, the primary name shows.
     * {@code NULL} means today.
     *
     * @param year     the year
     * @param expected the name for that year
     */
    @ParameterizedTest(name = "In {0}: {1}")
    @CsvSource(value = {
            "NULL, Oslo",
            "1876, Oslo",
            "1877, Kristiania",
            "1924, Kristiania",
            "1925, Oslo"
    }, nullValues = "NULL")
    void givenFormerName_whenGettingNameAtYear_thenFormerNameShowsOnlyInItsYears(Integer year, String expected) {
        // Given: OSLO

        // When
        String name = OSLO.nameAt(year);

        // Then
        assertEquals(expected, name);
    }

    /**
     * Names without years are other names, not former ones, so they never replace the primary name.
     */
    @Test
    void givenOtherLanguageNames_whenGettingNameAtYear_thenPrimaryNameShows() {
        // Given: SIBIU

        // When
        String name = SIBIU.nameAt(1890);

        // Then
        assertEquals("Sibiu", name);
    }

    /**
     * The parent is the one whose years include the given year; today means a parent with no end.
     * {@code NULL} means today.
     *
     * @param year           the year
     * @param expectedRomania whether the parent is Romania rather than Hungary
     */
    @ParameterizedTest(name = "In {0}: Romania {1}")
    @CsvSource(value = {
            "NULL, true",
            "1919, false",
            "1920, true",
            "1700, false"
    }, nullValues = "NULL")
    void givenParentsOverTime_whenGettingParentAtYear_thenParentForThatYearIsReturned(Integer year,
                                                                                     boolean expectedRomania) {
        // Given: SIBIU

        // When
        var parent = SIBIU.parentAt(year);

        // Then
        assertEquals(expectedRomania ? ROMANIA : HUNGARY, parent.orElseThrow());
    }

    /**
     * A year before any parent's range has no parent.
     */
    @Test
    void givenYearBeforeEveryParent_whenGettingParentAtYear_thenNoParentIsReturned() {
        // Given
        var place = new Place(PlaceID.newId(), PlaceType.CITY, new PlaceName("Sibiu", "ro", null), null,
                List.of(new PlaceParent(ROMANIA, new YearRange(1920, null))));

        // When / Then
        assertTrue(place.parentAt(1890).isEmpty());
    }

    /**
     * Search finds a place by any of its names, ignoring case and accents.
     *
     * @param query the search text
     */
    @ParameterizedTest(name = "Query [{0}]", quoteTextArguments = false)
    @ValueSource(strings = {"sibiu", "SIB", "Şibiu", "hermann", "nagyszeben", "", " "})
    void givenTextInAnyName_whenSearching_thenPlaceMatches(String query) {
        // Given: SIBIU

        // When / Then
        assertTrue(SIBIU.matches(query));
    }

    /**
     * Text in none of the names doesn't match.
     */
    @Test
    void givenTextInNoName_whenSearching_thenPlaceDoesNotMatch() {
        // Given
        var query = "cluj";

        // When / Then
        assertFalse(SIBIU.matches(query));
    }


    /**
     * A GeoNames ID has to be positive; GeoNames never uses zero or negative IDs.
     *
     * @param geonameId zero or negative
     */
    @ParameterizedTest(name = "GeoNames ID {0}")
    @ValueSource(longs = {0, -1})
    void givenNonPositiveGeonameId_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown(long geonameId) {
        // Given
        var name = new PlaceName("Andros", null, null);

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> new Place(PlaceID.newId(), PlaceType.ISLAND, name, null, null, geonameId));
    }

    /**
     * Linking a hand-entered place to GeoNames keeps everything else about it.
     */
    @Test
    void givenUnlinkedPlace_whenAddingGeonameId_thenOnlyTheGeonameIdChanges() {
        // Given
        var place = new Place(PlaceID.newId(), PlaceType.COUNTRY, new PlaceName("Greece", "en", null),
                List.of(new PlaceName("Ελλάδα", "el", null)), null);

        // When
        Place linked = place.withGeonameId(390903L);

        // Then
        assertEquals(390903L, linked.geonameId());
        assertEquals(place, new Place(linked.id(), linked.type(), linked.primaryName(), linked.alternateNames(),
                linked.parents()));
    }

}
