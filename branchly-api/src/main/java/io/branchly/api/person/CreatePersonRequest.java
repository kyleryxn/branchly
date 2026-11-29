package io.branchly.api.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.LifeEvent;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.person.Sex;
import io.branchly.domain.place.PlaceID;

import java.util.UUID;

/**
 * Request body for {@code POST /api/v1/trees/{treeId}/people}.
 *
 * @param givenName          the given (first) name, or {@code null} if unknown
 * @param surname            the family name (surname), or {@code null} if unknown
 * @param sex                {@code MALE}, {@code FEMALE}, or {@code UNKNOWN}; may be left out
 * @param birthDate          the birthdate, or {@code null} if unknown
 * @param birthPlaceId       the ID of the place the person was born, or {@code null} if unknown or only typed
 * @param birthPlaceText     the birth place as typed, when it isn't in the gazetteer yet; send this or
 *                           {@code birthPlaceId}, not both
 * @param birthPlaceRecorded the birth place as recorded at the time, such as "Menites, Ottoman Empire", or
 *                           {@code null}
 * @param deathDate          the death date, or {@code null} if unknown or still living
 * @param deathPlaceId       the ID of the place the person died, or {@code null} if unknown or only typed
 * @param deathPlaceText     the death place as typed, when it isn't in the gazetteer yet; send this or
 *                           {@code deathPlaceId}, not both
 * @param deathPlaceRecorded the death place as recorded at the time, or {@code null}
 */
public record CreatePersonRequest(
        String givenName,
        String surname,
        Sex sex,
        PartialDateRequest birthDate,
        UUID birthPlaceId,
        String birthPlaceText,
        String birthPlaceRecorded,
        PartialDateRequest deathDate,
        UUID deathPlaceId,
        String deathPlaceText,
        String deathPlaceRecorded
) {

    /** {@return the requested sex, or {@link Sex#UNKNOWN} if the request left it out} */
    Sex sexOrUnknown() {
        return sex == null ? Sex.UNKNOWN : sex;
    }

    /**
     * Gathers the birth fields into one event.
     *
     * @return the birth, with neither part known if none of its fields were sent
     * @throws IllegalArgumentException if the date has no year, or both a place ID and typed text were sent
     */
    LifeEvent birth() {
        return toLifeEvent(birthDate, birthPlaceId, birthPlaceText, birthPlaceRecorded);
    }

    /**
     * Gathers the death fields into one event.
     *
     * @return the death, with neither part known if none of its fields were sent
     * @throws IllegalArgumentException if the date has no year, or both a place ID and typed text were sent
     */
    LifeEvent death() {
        return toLifeEvent(deathDate, deathPlaceId, deathPlaceText, deathPlaceRecorded);
    }

    /**
     * Turns one event's request fields into a domain event. Blank text counts as none.
     *
     * @param date     the date, or {@code null}
     * @param id       the present-day place's UUID, or {@code null}
     * @param text     the present-day place as typed, or {@code null}
     * @param recorded the place as recorded at the time, or {@code null}
     * @return the event, with neither part known if nothing was sent
     * @throws IllegalArgumentException if the date has no year, both an ID and typed text were sent, or some
     *                                  text is too long
     */
    private static LifeEvent toLifeEvent(PartialDateRequest date, UUID id, String text, String recorded) {
        PartialDate domainDate = date == null ? null : date.toDomain();
        String typed = blankToNull(text);
        String asRecorded = blankToNull(recorded);
        EventPlace place = null;

        if (id != null || typed != null || asRecorded != null) {
            place = new EventPlace(id == null ? null : new PlaceID(id), typed, asRecorded);
        }

        return new LifeEvent(domainDate, place);
    }

    /**
     * Treats blank text as missing.
     *
     * @param text the text, or {@code null}
     * @return the text, or {@code null} if it's blank
     */
    private static String blankToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        return text;
    }

}