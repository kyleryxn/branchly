package io.branchly.domain.place;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link YearRange}.
 */
@Tag("yearRangeTests")
class YearRangeTest {

    /**
     * A range can't end before it starts.
     */
    @Test
    void givenFromAfterTo_whenCreatingRange_thenIllegalArgumentExceptionIsThrown() {
        // Given
        int from = 1900;
        int to = 1899;

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new YearRange(from, to));
    }

    /**
     * Both ends are inclusive, and a missing end is open. {@code NULL} in the CSV means an open end.
     *
     * @param from     the first year
     * @param to       the last year
     * @param year     the year to check
     * @param expected whether the range contains it
     */
    @ParameterizedTest(name = "{0}–{1} contains {2}: {3}")
    @CsvSource(value = {
            "1833, 2010, 1833, true",
            "1833, 2010, 2010, true",
            "1833, 2010, 1832, false",
            "1833, 2010, 2011, false",
            "1833, NULL, 2026, true",
            "NULL, 1832, 1000, true",
            "NULL, 1832, 1833, false",
            "NULL, NULL, 1,    true"
    }, nullValues = "NULL")
    void givenRange_whenCheckingYear_thenEndsAreInclusiveAndOpenEndsAreUnlimited(Integer from, Integer to, int year,
                                                                                 boolean expected) {
        // Given
        var range = new YearRange(from, to);

        // When
        boolean contains = range.contains(year);

        // Then
        assertEquals(expected, contains);
    }

    /**
     * Two ranges overlap when they share at least one year, including a shared end year.
     *
     * @param fromA    the first range's start
     * @param toA      the first range's end
     * @param fromB    the second range's start
     * @param toB      the second range's end
     * @param expected whether they overlap
     */
    @ParameterizedTest(name = "{0}–{1} and {2}–{3}: {4}")
    @CsvSource(value = {
            "NULL, 1832, 1833, NULL, false",
            "NULL, 1833, 1833, NULL, true",
            "1900, 1950, 1920, 1930, true",
            "1900, 1910, 1920, 1930, false",
            "NULL, NULL, 1920, 1930, true"
    }, nullValues = "NULL")
    void givenTwoRanges_whenCheckingOverlap_thenSharedYearsOverlap(Integer fromA, Integer toA, Integer fromB,
                                                                   Integer toB, boolean expected) {
        // Given
        var a = new YearRange(fromA, toA);
        var b = new YearRange(fromB, toB);

        // When / Then
        assertEquals(expected, a.overlaps(b));
        assertEquals(expected, b.overlaps(a));
    }

    /**
     * A range is current while it has no end, and bounded once it has either end.
     *
     * @param from            the first year
     * @param to              the last year
     * @param expectedBounded whether it's bounded
     * @param expectedCurrent whether it's current
     */
    @ParameterizedTest(name = "{0}–{1}: bounded {2}, current {3}")
    @CsvSource(value = {
            "NULL, NULL, false, true",
            "1833, NULL, true,  true",
            "NULL, 1832, true,  false"
    }, nullValues = "NULL")
    void givenRange_whenCheckingEnds_thenBoundedAndCurrentFollowTheEnds(Integer from, Integer to,
                                                                        boolean expectedBounded,
                                                                        boolean expectedCurrent) {
        // Given
        var range = new YearRange(from, to);

        // When / Then
        assertEquals(expectedBounded, range.isBounded());
        assertEquals(expectedCurrent, range.isCurrent());
    }

}
