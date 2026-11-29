package io.branchly.domain.person;

import io.branchly.domain.place.PlaceID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link EventPlace}: a present-day place (linked or typed) and how it was recorded.
 */
@Tag("eventPlaceTests")
class EventPlaceTest {

    /**
     * A linked place keeps its ID and has no text.
     */
    @Test
    void givenPlaceId_whenCreatingLinkedPlace_thenItIsLinkedWithNoText() {
        // Given
        var placeId = PlaceID.newId();

        // When
        var place = EventPlace.linked(placeId);

        // Then
        assertTrue(place.isLinked());
        assertEquals(placeId, place.placeId());
        assertNull(place.text());
    }

    /**
     * Typed text is trimmed and the place is not linked.
     */
    @Test
    void givenTextWithWhitespace_whenCreatingTypedPlace_thenTextIsTrimmedAndNotLinked() {
        // Given
        var text = "  Menites, Andros ";

        // When
        var place = EventPlace.typed(text);

        // Then
        assertFalse(place.isLinked());
        assertEquals("Menites, Andros", place.text());
        assertNull(place.placeId());
    }

    /**
     * Missing or blank text is rejected, so a typed place always says something.
     *
     * @param text null, empty, or whitespace only
     */
    @ParameterizedTest(name = "Text [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void givenBlankText_whenCreatingTypedPlace_thenIllegalArgumentExceptionIsThrown(String text) {
        // Given: the parameter

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> EventPlace.typed(text));
    }

    /**
     * Text longer than the column is rejected up front.
     */
    @Test
    void givenTextOverMaxLength_whenCreatingTypedPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var text = "a".repeat(EventPlace.MAX_TEXT_LENGTH + 1);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> EventPlace.typed(text));
    }

    /**
     * A missing place ID is rejected for a linked place.
     */
    @Test
    void givenNullPlaceId_whenCreatingLinkedPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        PlaceID placeId = null;

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> EventPlace.linked(placeId));
    }

    /**
     * A present-day place can't be both linked and typed.
     */
    @Test
    void givenPlaceIdAndText_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var placeId = PlaceID.newId();
        var text = "Andros";

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new EventPlace(placeId, text, null));
    }

    /**
     * A place known only as recorded is fine, and its text is trimmed.
     */
    @Test
    void givenOnlyRecordedText_whenCreatingPlace_thenItIsKeptTrimmedAndNotLinked() {
        // Given
        var recorded = " Menites, Ottoman Empire ";

        // When
        var place = EventPlace.asRecorded(recorded);

        // Then
        assertEquals("Menites, Ottoman Empire", place.recorded());
        assertFalse(place.isLinked());
        assertNull(place.text());
    }

    /**
     * A linked present-day place can carry how it was recorded too.
     */
    @Test
    void givenLinkedPlace_whenAddingRecordedText_thenBothAreKept() {
        // Given
        var placeId = PlaceID.newId();

        // When
        var place = EventPlace.linked(placeId).withRecorded("Menites, Ottoman Empire");

        // Then
        assertEquals(placeId, place.placeId());
        assertEquals("Menites, Ottoman Empire", place.recorded());
    }

    /**
     * An event place with nothing in it is rejected; unknown is {@code null}, not an empty place.
     */
    @Test
    void givenNothing_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown() {
        // Given: no parts

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new EventPlace(null, null, null));
    }

    /**
     * Blank or overlong recorded text is rejected.
     *
     * @param recorded blank, or one character too long
     */
    @ParameterizedTest(name = "Recorded [{0}]", quoteTextArguments = false)
    @MethodSource("badRecordedText")
    void givenBadRecordedText_whenCreatingPlace_thenIllegalArgumentExceptionIsThrown(String recorded) {
        // Given: the parameter

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> EventPlace.asRecorded(recorded));
    }

    /**
     * Recorded text that isn't allowed.
     *
     * @return null, blank, and overlong text
     */
    static Stream<String> badRecordedText() {
        return Stream.of(null, " ", "a".repeat(EventPlace.MAX_TEXT_LENGTH + 1));
    }

}
