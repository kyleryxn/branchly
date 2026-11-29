package io.branchly.api.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.LifeEvent;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.place.PlaceID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link CreatePersonRequest}'s gathering of the flat birth and death fields into life events.
 */
@Tag("createPersonRequestTests")
class CreatePersonRequestTest {

    /**
     * Each event gets its own date and place fields: a linked birth place with a date, and a typed death
     * place recorded differently, with no date.
     */
    @Test
    void givenBirthAndDeathFields_whenGatheringEvents_thenEachEventGetsItsOwnFields() {
        // Given
        UUID andros = UUID.randomUUID();
        var request = new CreatePersonRequest("Alex", null, null,
                new PartialDateRequest(1862, 6, 4), andros, null, null,
                null, null, "Hermannstadt", "Nagyszeben");

        // When
        LifeEvent birth = request.birth();
        LifeEvent death = request.death();

        // Then
        assertEquals(new LifeEvent(new PartialDate(1862, 6, 4), EventPlace.linked(new PlaceID(andros))), birth);
        assertEquals(new LifeEvent(null, EventPlace.typed("Hermannstadt").withRecorded("Nagyszeben")), death);
    }

    /**
     * Missing or blank place text counts as nothing sent, so an event with nothing else is unknown.
     *
     * @param text the typed and recorded text sent
     */
    @ParameterizedTest(name = "Text [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void givenNoDateAndBlankText_whenGatheringBirth_thenItIsUnknown(String text) {
        // Given
        var request = new CreatePersonRequest("Alex", null, null, null, null, text, text, null, null, null, null);

        // When
        LifeEvent birth = request.birth();

        // Then
        assertEquals(LifeEvent.UNKNOWN, birth);
    }

    /**
     * A place can't be both linked and typed, and a date needs a year; both are rejected as bad input.
     *
     * @param problem which mistake the request makes: LINKED_AND_TYPED or NO_YEAR
     */
    @ParameterizedTest(name = "Problem {0}", quoteTextArguments = false)
    @ValueSource(strings = {"LINKED_AND_TYPED", "NO_YEAR"})
    void givenInvalidDeathFields_whenGatheringDeath_thenIllegalArgumentExceptionIsThrown(String problem) {
        // Given
        var request = switch (problem) {
            case "LINKED_AND_TYPED" -> new CreatePersonRequest("Alex", null, null, null, null, null, null,
                    null, UUID.randomUUID(), "Sibiu", null);
            default -> new CreatePersonRequest("Alex", null, null, null, null, null, null,
                    new PartialDateRequest(null, 6, null), null, null, null);
        };

        // When / Then
        assertThrows(IllegalArgumentException.class, request::death);
    }

}