package io.branchly.api.person;

import io.branchly.domain.person.Person;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.person.Sex;

import java.util.Map;
import java.util.UUID;

/**
 * Response body describing a person.
 *
 * @param id         the person's ID
 * @param givenName  the given (first) name, or {@code null} if unknown
 * @param surname    the surname, or {@code null} if unknown
 * @param sex        the recorded sex
 * @param birthDate  the birth date, or {@code null} if unknown
 * @param birthPlace where the person was born, or {@code null} if unknown
 * @param deathDate  the death date, or {@code null} if unknown or still living
 * @param deathPlace where the person died, or {@code null} if unknown or still living
 */
public record PersonResponse(
        UUID id,
        String givenName,
        String surname,
        Sex sex,
        PartialDateResponse birthDate,
        PersonPlaceResponse birthPlace,
        PartialDateResponse deathDate,
        PersonPlaceResponse deathPlace
) {

    /**
     * Builds the response body for a person.
     *
     * @param person the domain person
     * @param places every place, by ID, to format the person's places with
     * @return the response DTO
     */
    public static PersonResponse from(Person person, Map<PlaceID, Place> places) {
        return new PersonResponse(
                person.personID().id(),
                person.name().givenName(),
                person.name().surname(),
                person.sex(),
                PartialDateResponse.from(person.birthDate()),
                PersonPlaceResponse.from(person.birthPlace(), person.birthDate(), places),
                PartialDateResponse.from(person.deathDate()),
                PersonPlaceResponse.from(person.deathPlace(), person.deathDate(), places));
    }

}
