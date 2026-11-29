package io.branchly.domain.person;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * A date that may be known only to the year or the month, as is common in genealogy records.
 *
 * <p>Compare partial dates as ranges using {@link #earliest()} and {@link #latest()}, rather than
 * inventing a precise day.
 *
 * @param year  the year, 1–9999
 * @param month the month (1–12), or {@code null} if unknown
 * @param day   the day of the month, or {@code null} if unknown
 */
public record PartialDate(int year, Integer month, Integer day) {

    /**
     * Creates a date known to year, year-month, or full-day precision.
     *
     * @param year  the year, 1–9999
     * @param month the month (1–12), or {@code null} if unknown
     * @param day   the day of the month, or {@code null} if unknown; requires {@code month}
     * @throws IllegalArgumentException    if the year or month is out of range, or a day is given without a month
     * @throws java.time.DateTimeException if the day doesn't exist in that month (e.g. 1900-02-29)
     */
    public PartialDate {
        if (year < 1 || year > 9999) {
            throw new IllegalArgumentException("Year must be between 1 and 9999, but was " + year);
        }

        if (month == null && day != null) {
            throw new IllegalArgumentException("Day " + day + " was given without a month");
        }

        if (month != null && (month < 1 || month > 12)) {
            throw new IllegalArgumentException("Month must be between 1 and 12, but was " + month);
        }

        if (day != null && !YearMonth.of(year, month).isValidDay(day)) {
            throw new DateTimeException(year + "/" + month + " has no day " + day);
        }
    }

    /**
     * Returns the first calendar day this date could refer to.
     *
     * @return the date, with an unknown month filled in as January and an unknown day as the 1st
     */
    public LocalDate earliest() {
        return LocalDate.of(year, month == null ? 1 : month, day == null ? 1 : day);
    }

    /**
     * Returns the last calendar day this date could refer to.
     *
     * @return the date, with an unknown day filled in as the end of the month and an unknown month as December 31
     */
    public LocalDate latest() {
        if (day != null) {
            return LocalDate.of(year, month, day);
        }
        if (month != null) {
            return YearMonth.of(year, month).atEndOfMonth();
        }
        return LocalDate.of(year, 12, 31);
    }

}
