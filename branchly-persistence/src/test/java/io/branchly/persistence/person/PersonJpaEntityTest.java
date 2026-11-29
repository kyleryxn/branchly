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
     * Linked places, typed places, and unknown places all survive the trip to the entity and back.
     *
     * @param birthKind how the birth place is known: LINKED, TYPED, RECORDED, LINKED_RECORDED, or NONE
     * @param deathKind how the death place is known: LINKED, TYPED, RECORDED, LINKED_RECORDED, or NONE
     */
    @ParameterizedTest(name = "Birth place {0}, death place {1}")
    @CsvSource({"LINKED, LINKED", "LINKED, TYPED", "TYPED, NONE", "NONE, LINKED", "RECORDED, LINKED_RECORDED",
            "LINKED_RECORDED, RECORDED", "NONE, NONE"})
    void givenPersonWithPlaces_whenConvertingToEntityAndBack_thenPlacesAreKept(String birthKind,
                                                                              String deathKind) {
        // Given
        EventPlace birthPlace = place(birthKind, "Menites, Andros");
        EventPlace deathPlace = place(deathKind, "Sibiu");
        var person = new Person(PersonID.newId(), TreeID.newId(), new PersonName("Alex", null), Sex.UNKNOWN,
                new PartialDate(1890, null, null), birthPlace, null, deathPlace);

        // When
        Person roundTripped = PersonJpaEntity.fromDomain(person).toDomain();

        // Then
        assertEquals(birthPlace, roundTripped.birthPlace());
        assertEquals(deathPlace, roundTripped.deathPlace());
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
