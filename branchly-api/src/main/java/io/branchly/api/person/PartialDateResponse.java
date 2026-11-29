package io.branchly.api.person;

import io.branchly.domain.person.PartialDate;

/**
 * JSON form of a partial date in response bodies. Unknown parts are left out of the JSON.
 *
 * <p>Kept separate from the domain {@link PartialDate} so a change to the domain type doesn't
 * silently change the JSON.
 *
 * @param year  the year
 * @param month the month (1–12), or {@code null} if unknown
 * @param day   the day of the month, or {@code null} if unknown
 */
public record PartialDateResponse(int year, Integer month, Integer day) {

    /**
     * Builds the response form of a date.
     *
     * @param date the domain date, or {@code null}
     * @return the response DTO, or {@code null} if {@code date} is null
     */
    static PartialDateResponse from(PartialDate date) {
        if (date == null) {
            return null;
        }

        return new PartialDateResponse(date.year(), date.month(), date.day());
    }

}
