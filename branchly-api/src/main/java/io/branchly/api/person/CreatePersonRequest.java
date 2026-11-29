package io.branchly.api.person;

import io.branchly.domain.person.Sex;

import java.util.UUID;

/**
 * Request body for {@code POST /api/v1/trees/{treeId}/people}.
 *
 * @param givenName    the given (first) name, or {@code null} if unknown
 * @param surname      the family name (surname), or {@code null} if unknown
 * @param sex          {@code MALE}, {@code FEMALE}, or {@code UNKNOWN}; may be left out
 * @param birthDate    the birthdate, or {@code null} if unknown
 * @param birthPlaceId   the ID of the place the person was born, or {@code null} if unknown or only typed
 * @param birthPlaceText the birth place as typed, when it isn't in the gazetteer yet; send this or
 *                       {@code birthPlaceId}, not both
 * @param birthPlaceRecorded the birth place as recorded at the time, such as "Menites, Ottoman Empire", or
 *                       {@code null}
 * @param deathDate      the death date, or {@code null} if unknown or still living
 * @param deathPlaceId   the ID of the place the person died, or {@code null} if unknown or only typed
 * @param deathPlaceText the death place as typed, when it isn't in the gazetteer yet; send this or
 *                       {@code deathPlaceId}, not both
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

}
