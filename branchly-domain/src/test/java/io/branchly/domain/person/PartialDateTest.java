package io.branchly.domain.person;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.converter.JavaTimeConversionPattern;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.DateTimeException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for {@link PartialDate} validation and range bounds. */
@Tag("partialDateTests")
class PartialDateTest {

    /**
     * Real calendar days are accepted, including leap days and the edges of the supported range.
     *
     * @param year  the year
     * @param month the month
     * @param day   the day of the month
     */
    @ParameterizedTest(name = "{0}/{1}/{2}", quoteTextArguments = false)
    @CsvSource({"2000, 3, 29", "2024, 2, 29", "1890, 12, 31", "1, 1, 1", "9999, 12, 31"})
    void givenRealCalendarDay_whenCreatingDate_thenDateIsAccepted(int year, int month, int day) {
        // Given: the parameters

        // When / Then
        assertDoesNotThrow(() -> new PartialDate(year, month, day));
    }

    /**
     * Days that don't exist are rejected by {@code java.time}. 1900 isn't a leap year: it's divisible
     * by 100 but not by 400.
     *
     * @param year  the year
     * @param month the month
     * @param day   a day that doesn't exist in that month
     */
    @ParameterizedTest(name = "{0}/{1}/{2}", quoteTextArguments = false)
    @CsvSource({"1900, 2, 29", "2023, 2, 29", "2024, 2, 30", "2024, 4, 31", "2026, 11, 31"})
    void givenNonexistentCalendarDay_whenCreatingDate_thenDatTimeExceptionIsThrown(int year, Integer month, Integer day) {
        // Given: the parameters

        // When / Then
        assertThrows(DateTimeException.class, () -> new PartialDate(year, month, day));
    }

    /**
     * Years outside 1–9999 are rejected.
     *
     * @param year a year outside the supported range
     */
    @ParameterizedTest(name = "year {0}")
    @ValueSource(ints = {-1, 0, 10000})
    void givenNonExistentCalendarYear_whenCreatingDate_thenIllegalArgumentExceptionIsThrown(int year) {
        // Given: the parameters

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PartialDate(year, null, null));
    }

    /**
     * Months outside 1–12 are rejected.
     *
     * @param month a month outside 1–12
     */
    @ParameterizedTest(name = "month {0}", quoteTextArguments = false)
    @ValueSource(ints = {-1, 0, 13})
    void givenNonExistentCalendarMonth_whenCreatingDate_thenIllegalArgumentExceptionIsThrown(int month) {
        // Given: the parameters

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PartialDate(2026, month, null));
    }

    /**
     * A day can't be given without its month.
     *
     * @param day any day of the month
     */
    @ParameterizedTest(name = "the {0}th", quoteTextArguments = false)
    @ValueSource(ints = {4, 15, 30})
    void givenDayWithoutMonth_whenCreatingDate_thenIllegalArgumentExceptionIsThrown(int day) {
        // Given: the parameters

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PartialDate(1890, null, day));
    }

    /**
     * A partial date's range covers every day it could mean. An empty CSV cell is {@code null}.
     *
     * @param year     the year
     * @param month    the month, or {@code null}
     * @param day      the day, or {@code null}
     * @param earliest the expected first possible day
     * @param latest   the expected last possible day
     */
    @ParameterizedTest(name = "{0}/{1}/{2} spans {3} to {4}", quoteTextArguments = false)
    @CsvSource({
            "1890,   ,   , 1890/01/01, 1890/12/31",
            "1890,  2,   , 1890/02/01, 1890/02/28",
            "1888,  2,   , 1888/02/01, 1888/02/29",
            "1890,  3, 15, 1890/03/15, 1890/03/15"
    })
    void givenPartialDate_whenGettingRange_thenRangeCoversEveryPossibleDay(
            int year, Integer month, Integer day,
            @JavaTimeConversionPattern("yyyy/MM/dd") LocalDate earliest,
            @JavaTimeConversionPattern("yyyy/MM/dd") LocalDate latest) {

        // Given
        var date = new PartialDate(year, month, day);

        // When
        LocalDate actualEarliest = date.earliest();
        LocalDate actualLatest = date.latest();

        // Then
        assertEquals(earliest, actualEarliest);
        assertEquals(latest, actualLatest);
    }

}
