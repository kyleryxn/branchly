package io.branchly.domain.place;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PlaceName} normalization and limits.
 */
@Tag("placeNameTests")
class PlaceNameTest {

    /**
     * The name and language are trimmed, and a name without years gets {@link YearRange#ALWAYS}.
     */
    @Test
    void givenNameWithWhitespace_whenCreatingName_thenNameAndLanguageAreTrimmed() {
        // Given
        var text = "  Hermannstadt ";
        var language = " de ";

        // When
        var name = new PlaceName(text, language, null);

        // Then
        assertEquals("Hermannstadt", name.name());
        assertEquals("de", name.language());
        assertEquals(YearRange.ALWAYS, name.years());
    }

    /**
     * A missing or blank name is rejected.
     *
     * @param text null, empty, or whitespace only
     */
    @ParameterizedTest(name = "Name [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void givenBlankName_whenCreatingName_thenIllegalArgumentExceptionIsThrown(String text) {
        // Given: the parameter

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PlaceName(text, null, null));
    }

    /**
     * A name longer than the column is rejected up front.
     */
    @Test
    void givenNameOverMaxLength_whenCreatingName_thenIllegalArgumentExceptionIsThrown() {
        // Given
        var text = "a".repeat(PlaceName.MAX_LENGTH + 1);

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PlaceName(text, null, null));
    }

    /**
     * Language tags with a region or script are accepted as written.
     *
     * @param language a valid tag
     */
    @ParameterizedTest(name = "Language [{0}]")
    @ValueSource(strings = {"el", "ro", "hun", "de-AT", "sr-Latn"})
    void givenLanguageTag_whenCreatingName_thenLanguageIsKept(String language) {
        // Given: the parameter

        // When
        var name = new PlaceName("Sibiu", language, null);

        // Then
        assertEquals(language, name.language());
    }

    /**
     * A blank language means unknown.
     *
     * @param language null, empty, or whitespace only
     */
    @ParameterizedTest(name = "Language [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void givenBlankLanguage_whenCreatingName_thenLanguageIsNull(String language) {
        // Given: the parameter

        // When
        var name = new PlaceName("Sibiu", language, null);

        // Then
        assertNull(name.language());
    }

    /**
     * Language names and malformed tags are rejected, so stored languages stay comparable.
     *
     * @param language something that isn't a language tag
     */
    @ParameterizedTest(name = "Language [{0}]")
    @ValueSource(strings = {"Greek", "e", "el_GR", "12"})
    void givenNotALanguageTag_whenCreatingName_thenIllegalArgumentExceptionIsThrown(String language) {
        // Given: the parameter

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PlaceName("Sibiu", language, null));
    }

}
