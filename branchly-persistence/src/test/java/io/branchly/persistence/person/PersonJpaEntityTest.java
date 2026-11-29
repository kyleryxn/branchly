package io.branchly.persistence.person;

import io.branchly.domain.person.*;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.tree.TreeID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link PersonJpaEntity}'s conversion to and from the domain {@link Person}.
 */
@Tag("personJpaEntityTests")
class PersonJpaEntityTest {

    /**
     * Births and deaths with every kind of place, with or without a date, survive the trip to the entity
     * and back; an event with nothing known comes back as {@link LifeEvent#UNKNOWN}.
     *
     * @param birthKind how the birth place is known: LINKED, TYPED, RECORDED, LINKED_RECORDED, or NONE
     * @param birthYear the birth year, or empty if unknown
     * @param deathKind how the death place is known: LINKED, TYPED, RECORDED, LINKED_RECORDED, or NONE
     * @param deathYear the death year, or empty if unknown
     */
    @ParameterizedTest(name = "Birth {0} {1}, death {2} {3}")
    @CsvSource({"LINKED, 1862, LINKED, 1930", "LINKED, , TYPED, 1930", "TYPED, 1862, NONE, ", "NONE, 1862, LINKED, ",
            "RECORDED, , LINKED_RECORDED, 1930", "LINKED_RECORDED, 1862, RECORDED, ", "NONE, , NONE, "})
    void givenPersonWithEvents_whenConvertingToEntityAndBack_thenEventsAreKept(String birthKind, Integer birthYear,
                                                                              String deathKind, Integer deathYear) {
        // Given
        LifeEvent birth = new LifeEvent(date(birthYear), place(birthKind, "Menites, Andros"));
        LifeEvent death = new LifeEvent(date(deathYear), place(deathKind, "Sibiu"));
        var person = new Person(PersonID.newId(), TreeID.newId(), new PersonName("Alex", null), Sex.UNKNOWN,
                birth, death);

        // When
        Person roundTripped = PersonJpaEntity.fromDomain(person).toDomain();

        // Then
        assertEquals(birth, roundTripped.birth());
        assertEquals(death, roundTripped.death());
    }

    /**
     * Builds a date in June of the given year.
     *
     * @param year the year, or {@code null}
     * @return the date, or {@code null} if {@code year} is null
     */
    private static PartialDate date(Integer year) {
        return year == null ? null : new PartialDate(year, 6, null);
    }

    /**
     * Builds an event place of the given kind.
     *
     * @param kind LINKED, TYPED, RECORDED, LINKED_RECORDED, or NONE
     * @param text the text for a typed or recorded place
     * @return the event place, or {@code null} for NONE
     */
    private static EventPlace place(String kind, String text) {
        return switch (kind) {
            case "LINKED" -> EventPlace.linked(PlaceID.newId());
            case "TYPED" -> EventPlace.typed(text);
            case "RECORDED" -> EventPlace.asRecorded(text);
            case "LINKED_RECORDED" -> EventPlace.linked(PlaceID.newId()).withRecorded(text);
            default -> null;
        };
    }

}