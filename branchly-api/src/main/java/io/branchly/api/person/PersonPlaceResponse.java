package io.branchly.api.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.place.PlaceUtil;

import java.util.Map;
import java.util.UUID;

/**
 * Where a life event happened, formatted for display: the present-day place, and how it read at the time.
 *
 * @param id         the present-day place's ID, or {@code null} if it's only typed text or unknown
 * @param current    the place as it reads today, such as {@code "Andros, Kyklades, Southern Aegean, Greece"},
 *                   or {@code null} if only the recorded place is known
 * @param historical the place as recorded at the time, or else as the gazetteer says it read in the event's
 *                   year, such as {@code "Andros, Ottoman Empire"}; {@code null} if unknown or the same as today
 */
public record PersonPlaceResponse(UUID id, String current, String historical) {

    /**
     * Builds the response form of an event's place.
     *
     * @param eventPlace the place, or {@code null} if unknown
     * @param date       the event's date, or {@code null} if unknown
     * @param places     every place, by ID
     * @return the response DTO, or {@code null} if {@code eventPlace} is null
     */
    static PersonPlaceResponse from(EventPlace eventPlace, PartialDate date, Map<PlaceID, Place> places) {
        if (eventPlace == null) {
            return null;
        }

        UUID id = null;
        String current = eventPlace.text();
        String historical = eventPlace.recorded();

        if (eventPlace.isLinked()) {
            Place place = places.get(eventPlace.placeId());
            Integer year = date == null ? null : date.year();

            id = eventPlace.placeId().id();
            current = PlaceUtil.format(place, null, places);

            if (historical == null) {
                historical = PlaceUtil.formatHistorical(place, year, places);
            }
        }

        if (historical != null && historical.equalsIgnoreCase(current)) {
            historical = null;
        }

        return new PersonPlaceResponse(id, current, historical);
    }

}
