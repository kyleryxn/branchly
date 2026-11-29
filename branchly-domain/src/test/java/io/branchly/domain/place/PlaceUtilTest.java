package io.branchly.domain.place;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PlaceUtil}, on a small gazetteer around the island of Andros.
 */
@Tag("placeUtilTests")
class PlaceUtilTest {

    /** Greece. */
    private static final Place GREECE = place(PlaceType.COUNTRY, "Greece");

    /** The Ottoman Empire, which held Andros until 1832. */
    private static final Place OTTOMAN_EMPIRE = place(PlaceType.COUNTRY, "Ottoman Empire");

    /** The Southern Aegean region, created in 2011. */
    private static final Place SOUTHERN_AEGEAN = place(PlaceType.REGION, "Southern Aegean",
            new PlaceParent(GREECE.id(), null));

    /** Kyklades: directly in Greece until 2010, in the Southern Aegean region since 2011. */
    private static final Place KYKLADES = place(PlaceType.REGIONAL_UNIT, "Kyklades",
            new PlaceParent(GREECE.id(), new YearRange(1833, 2010)),
            new PlaceParent(SOUTHERN_AEGEAN.id(), new YearRange(2011, null)));

    /** Andros: Ottoman until 1832, in Kyklades from 1833. */
    private static final Place ANDROS = place(PlaceType.ISLAND, "Andros",
            new PlaceParent(OTTOMAN_EMPIRE.id(), new YearRange(null, 1832)),
            new PlaceParent(KYKLADES.id(), new YearRange(1833, null)));

    /** A village on Andros. */
    private static final Place MENITES = place(PlaceType.VILLAGE, "Menites", new PlaceParent(ANDROS.id(), null));

    /** Every place above, by ID. */
    private static final Map<PlaceID, Place> PLACES = Stream.of(GREECE, OTTOMAN_EMPIRE, SOUTHERN_AEGEAN, KYKLADES,
            ANDROS, MENITES).collect(Collectors.toMap(Place::id, Function.identity()));

    /**
     * The hierarchy is walked as it was in the given year. {@code NULL} means today.
     *
     * @param year     the year
     * @param expected the formatted place
     */
    @ParameterizedTest(name = "Menites in {0}: {1}")
    @CsvSource(value = {
            "NULL, 'Menites, Andros, Kyklades, Southern Aegean, Greece'",
            "2011, 'Menites, Andros, Kyklades, Southern Aegean, Greece'",
            "1890, 'Menites, Andros, Kyklades, Greece'",
            "1833, 'Menites, Andros, Kyklades, Greece'",
            "1820, 'Menites, Andros, Ottoman Empire'"
    }, nullValues = "NULL")
    void givenVillage_whenFormattingForYear_thenHierarchyOfThatYearIsUsed(Integer year, String expected) {
        // Given: MENITES and PLACES

        // When
        String formatted = PlaceUtil.format(MENITES, year, PLACES);

        // Then
        assertEquals(expected, formatted);
    }

    /**
     * A place higher up formats from its own level, so less-precise records still read well.
     */
    @Test
    void givenIsland_whenFormattingToday_thenFormatStartsAtTheIsland() {
        // Given: ANDROS and PLACES

        // When
        String formatted = PlaceUtil.format(ANDROS, null, PLACES);

        // Then
        assertEquals("Andros, Kyklades, Southern Aegean, Greece", formatted);
    }

    /**
     * An unknown place formats as empty text, so callers don't need a null check.
     */
    @Test
    void givenUnknownPlace_whenFormatting_thenResultIsEmpty() {
        // Given
        Place place = null;

        // When / Then
        assertEquals("", PlaceUtil.format(place, null, PLACES));
    }

    /**
     * A parent that isn't in the map ends the walk instead of failing.
     */
    @Test
    void givenParentMissingFromMap_whenFormatting_thenWalkStopsThere() {
        // Given
        var places = Map.of(MENITES.id(), MENITES);

        // When
        String formatted = PlaceUtil.format(MENITES, null, places);

        // Then
        assertEquals("Menites", formatted);
    }

    /**
     * A cycle in stored data can't make formatting loop forever; each place is visited once.
     */
    @Test
    void givenCycleInData_whenFormatting_thenEachPlaceAppearsOnce() {
        // Given
        var aId = PlaceID.newId();
        var bId = PlaceID.newId();
        var a = new Place(aId, PlaceType.OTHER, new PlaceName("A", null, null), null,
                List.of(new PlaceParent(bId, null)));
        var b = new Place(bId, PlaceType.OTHER, new PlaceName("B", null, null), null,
                List.of(new PlaceParent(aId, null)));

        // When
        String formatted = PlaceUtil.format(a, null, Map.of(aId, a, bId, b));

        // Then
        assertEquals("A, B", formatted);
    }

    /**
     * The historical form is only given when it differs from today's. {@code NULL} means an unknown year.
     *
     * @param year     the event's year
     * @param expected the historical form, or {@code NULL} when there's nothing to add
     */
    @ParameterizedTest(name = "Andros in {0}: {1}")
    @CsvSource(value = {
            "1820, 'Andros, Ottoman Empire'",
            "1890, 'Andros, Kyklades, Greece'",
            "2020, NULL",
            "NULL, NULL"
    }, nullValues = "NULL")
    void givenEventYear_whenFormattingHistorical_thenOnlyAChangedFormIsReturned(Integer year, String expected) {
        // Given: ANDROS and PLACES

        // When
        String historical = PlaceUtil.formatHistorical(ANDROS, year, PLACES);

        // Then
        assertEquals(expected, historical);
    }

    /**
     * Containment follows every parent link, whatever its years, and a place counts as within itself.
     *
     * @param place    the place to start from
     * @param ancestor the place to look for
     * @param expected whether {@code place} is within {@code ancestor}
     */
    @ParameterizedTest(name = "{0} within {1}: {2}")
    @CsvSource({
            "Menites, Greece,          true",
            "Menites, Ottoman Empire,  true",
            "Andros,  Andros,          true",
            "Greece,  Andros,          false",
            "Kyklades, Ottoman Empire, false"
    })
    void givenTwoPlaces_whenCheckingWithin_thenAnyParentPathCounts(String place, String ancestor,
                                                                   boolean expected) {
        // Given
        PlaceID placeId = idOf(place);
        PlaceID ancestorId = idOf(ancestor);

        // When
        boolean within = PlaceUtil.isWithin(placeId, ancestorId, PLACES);

        // Then
        assertEquals(expected, within);
    }

    /**
     * Builds a test place with an English name.
     *
     * @param type    the place's type
     * @param name    its primary name
     * @param parents its parents
     * @return the place
     */
    private static Place place(PlaceType type, String name, PlaceParent... parents) {
        return new Place(PlaceID.newId(), type, new PlaceName(name, "en", null), null, List.of(parents));
    }

    /**
     * Finds a test place's ID by its name.
     *
     * @param name the primary name
     * @return the place's ID
     */
    private static PlaceID idOf(String name) {
        return PLACES.values().stream()
                .filter(place -> place.primaryName().name().equals(name))
                .findFirst()
                .orElseThrow()
                .id();
    }

}
