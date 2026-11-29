package io.branchly.domain.person;

import io.branchly.domain.tree.TreeID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PersonName} normalization and {@link Person} validation.
 */
@Tag("personNameTests")
class PersonNameTest {
    private static final PersonName NAME = new PersonName("Alex", null);

    /**
     * Birth and death dates whose ranges allow birth on or before death.
     *
     * @return pairs of (birth, null, death, null)
     */
    private static Stream<Arguments> birthThatMayPrecedeDeath() {
        return Stream.of(
                Arguments.arguments(new PartialDate(1890, null, null), new PartialDate(1890, 3, null)),  // same year
                Arguments.arguments(new PartialDate(1890, null, null), new PartialDate(1890, null, null)),
                Arguments.arguments(new PartialDate(1890, 5, null), new PartialDate(1890, 5, 10)),      // same month
                Arguments.arguments(new PartialDate(1890, 5, 10), new PartialDate(1890, 5, 10)),        // same day
                Arguments.arguments(new PartialDate(1850, null, null), new PartialDate(1920, null, null)));
    }

    /**
     * Birth and death dates where birth must fall after death.
     *
     * @return pairs of (birth, null, death, null)
     */
    private static Stream<Arguments> birthDefinitelyAfterDeath() {
        return Stream.of(
                Arguments.arguments(new PartialDate(1891, null, null), new PartialDate(1890, null, null)),
                Arguments.arguments(new PartialDate(1890, 6, null), new PartialDate(1890, 5, null)),
                Arguments.arguments(new PartialDate(1890, 5, 11), new PartialDate(1890, 5, 10)),
                Arguments.arguments(new PartialDate(1891, 1, 1), new PartialDate(1890, null, null)));
    }

    /**
     * A missing or blank name part is stored as unknown ({@code null}).
     *
     * @param givenName null, empty, or whitespace only
     */
    @ParameterizedTest(name = "Given name [{0}]", quoteTextArguments = false)
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void givenBlankGivenName_whenCreatingName_thenGivenNameIsNull(String givenName) {
        // Given: the parameter and a known family name

        // When
        var name = new PersonName(givenName, "Example");

        // Then
        assertNull(name.givenName());
    }

    /**
     * Leading and trailing whitespace is trimmed from name parts.
     *
     * @param givenName a name with surrounding whitespace
     */
    @ParameterizedTest(name = "Given name [{0}]", quoteTextArguments = false)
    @ValueSource(strings = {" Alex", "Alex ", " Alex ", "\t\nAlex"})
    void givennNameWithSurroundingWhitespace_whenCreatingName_thenWhitespaceIsTrimmed(String givenName) {
        // Given: the parameter

        // When
        var name = new PersonName(givenName, null);

        // Then
        assertEquals("Alex", name.givenName());
    }

    /**
     * A name needs at least one known part. {@code NULL} in the CSV means a {@code null} argument.
     *
     * @param givenName  a missing or blank given name
     * @param familyName a missing or blank family name
     */
    @ParameterizedTest(name = "Given name [{0}] [{1}]", quoteTextArguments = false)
    @CsvSource(value = {
            "NULL, NULL",
            "'', ''",
            "' ', NULL",
            "NULL, '  '"
    }, nullValues = "NULL")
    void givenOnlyBlankNameParts_whenCreatingName_thenIllegalArgumentExceptionIsThrown(String givenName, String familyName) {
        // Given: the parameters

        // When / Then
        assertThrows(IllegalArgumentException.class, () -> new PersonName(givenName, familyName));
    }

    /**
     * Overlapping date ranges are not a contradiction: born 1890 and died March 1890 is possible.
     *
     * @param birth the birth date
     * @param death the death date
     */
    @ParameterizedTest(name = "Born {0}, died {1}")
    @MethodSource("birthThatMayPrecedeDeath")
    void givenBirthThatMayPrecedeDeath_whenCreatingPerson_thenPersonIsCreated(PartialDate birth, PartialDate death) {
        // Given: the parameters

        // When / Then
        assertDoesNotThrow(() -> new Person(PersonID.newId(), TreeID.newId(), NAME, Sex.UNKNOWN,
                new LifeEvent(birth, null), new LifeEvent(death, null)));
    }

    /**
     * A birth that must fall after the death is rejected.
     *
     * @param birth the birth date
     * @param death the death date
     */
    @ParameterizedTest(name = "Born {0}, died {1}")
    @MethodSource("birthDefinitelyAfterDeath")
    void givenBirthAfterDeath_whenCreatingPerson_thenIllegalArgumentExceptionIsThrown(
            PartialDate birth, PartialDate death) {
        // Given: the parameters

        // When / Then
        assertThrows(IllegalArgumentException.class,
                () -> new Person(PersonID.newId(), TreeID.newId(), NAME, Sex.UNKNOWN,
                        new LifeEvent(birth, null), new LifeEvent(death, null)));
    }

    /**
     * Sex is never null: an unknown sex is {@link Sex#UNKNOWN}.
     *
     * @param sex the person's sex
     */
    @ParameterizedTest(name = "Sex {0}", quoteTextArguments = false)
    @NullSource
    void givenNullSex_whenCreatingPerson_thenNullPointerExceptionIsThrown(Sex sex) {
        // Given: the parameter

        // When / Then
        assertThrows(NullPointerException.class,
                () -> new Person(PersonID.newId(), TreeID.newId(), NAME, sex, null, null));
    }

    /**
     * A person with no birth or death given has both as {@link LifeEvent#UNKNOWN}, never {@code null}.
     */
    @Test
    void givenNoEvents_whenCreatingPerson_thenBirthAndDeathAreUnknown() {
        // Given / When
        var person = new Person(PersonID.newId(), TreeID.newId(), NAME, Sex.UNKNOWN, null, null);

        // Then
        assertSame(LifeEvent.UNKNOWN, person.birth());
        assertSame(LifeEvent.UNKNOWN, person.death());
    }

}