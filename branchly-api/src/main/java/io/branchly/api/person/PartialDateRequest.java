package io.branchly.api.person;

import io.branchly.domain.person.PartialDate;

/**
 * JSON form of a partial date in request bodies.
 *
 * @param year  the year; required whenever the date is present
 * @param month the month (1–12), or {@code null} if unknown
 * @param day   the day of the month, or {@code null} if unknown
 */
public record PartialDateRequest(Integer year, Integer month, Integer day) {

    /**
     * Converts the request to a domain date.
     *
     * @return the partial date
     * @throws IllegalArgumentException    if the year is missing, or the month or day is out of range
     * @throws java.time.DateTimeException if the day doesn't exist in that month
     */
    PartialDate toDomain() {
        if (year == null) {
            throw new IllegalArgumentException("A date must include a year");
        }

        return new PartialDate(year, month, day);
    }

}
