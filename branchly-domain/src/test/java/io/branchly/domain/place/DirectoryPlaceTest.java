package io.branchly.domain.place;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link DirectoryPlace}: a place found in an outside directory, and the name it was found by.
 */
@Tag("directoryPlaceTests")
class DirectoryPlaceTest {

    /**
     * A place found by another of its names keeps that name.
     */
    @Test
    void givenOldName_whenAddingMatchedName_thenItIsKept() {
        // Given
        var place = new DirectoryPlace(669135L, "Dumbrăveni", PlaceType.TOWN, "Dumbrăveni, Sibiu, Romania");

        // When
        var found = place.withMatchedName("Erzsébetváros");

        // Then
        assertEquals("Erzsébetváros", found.matchedName());
        assertEquals("Dumbrăveni, Sibiu, Romania", found.formatted());
    }

    /**
     * A matched name that says nothing new, being missing, blank, or the place's own name in any case or
     * accents, is dropped.
     *
     * @param matchedName the name the search found the place by
     */
    @ParameterizedTest(name = "Matched name [{0}]", quoteTextArguments = false)
    @NullSource
    @ValueSource(strings = {" ", "Dumbrăveni", "dumbraveni"})
    void givenNothingNew_whenAddingMatchedName_thenItIsDropped(String matchedName) {
        // Given
        var place = new DirectoryPlace(669135L, "Dumbrăveni", PlaceType.TOWN, "Dumbrăveni, Sibiu, Romania");

        // When
        var found = place.withMatchedName(matchedName);

        // Then
        assertNull(found.matchedName());
    }

}
