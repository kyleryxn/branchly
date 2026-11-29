package io.branchly.domain.person;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link LifeEvent}: when and where something in a person's life happened.
 */
@Tag("lifeEventTests")
class LifeEventTest {

    /**
     * Pairs of events and whether the first must have happened after the second.
     *
     * @return (event, other, expected) triples
     */
    private static Stream<Arguments> eventOrder() {
        return Stream.of(
                Arguments.arguments(inYear(1891), inYear(1890), true),
                Arguments.arguments(inYear(1890), new LifeEvent(new PartialDate(1890, 3, null), null), false),
                Arguments.arguments(inYear(1890), inYear(1890), false),
                Arguments.arguments(inYear(1850), inYear(1920), false),
                Arguments.arguments(inYear(1891), LifeEvent.UNKNOWN, false),
                Arguments.arguments(LifeEvent.UNKNOWN, inYear(1890), false),
                Arguments.arguments(new LifeEvent(null, EventPlace.typed("Sibiu")), inYear(1890), false));
    }

    /**
     * Only an event whose whole date range falls after the other's counts as after it; an unknown date is
     * never after anything.
     *
     * @param event    the event
     * @param other    the event it's compared with
     * @param expected whether {@code event} must have happened after {@code other}
     */
    @ParameterizedTest(name = "{0} after {1}: {2}")
    @MethodSource("eventOrder")
    void givenTwoEvents_whenComparing_thenOnlyDefinitelyLaterDatesAreAfter(LifeEvent event, LifeEvent other,
                                                                           boolean expected) {
        // Given: the parameters

        // When
        boolean after = event.isDefinitelyAfter(other);

        // Then
        assertEquals(expected, after);
    }

    /**
     * An event's year is its date's year, or {@code null} without a date.
     */
    @Test
    void givenEventsWithAndWithoutDate_whenGettingYear_thenItIsTheDatesYear() {
        // Given
        var dated = new LifeEvent(new PartialDate(1862, 6, 4), null);
        var placeOnly = new LifeEvent(null, EventPlace.typed("Dumbrăveni"));

        // When / Then
        assertEquals(1862, dated.year());
        assertNull(placeOnly.year());
    }

    /**
     * A missing event becomes {@link LifeEvent#UNKNOWN}, and a known one is kept.
     */
    @Test
    void givenMissingAndKnownEvents_whenCallingOrUnknown_thenOnlyMissingOneIsReplaced() {
        // Given
        var known = inYear(1890);

        // When / Then
        assertSame(LifeEvent.UNKNOWN, LifeEvent.orUnknown(null));
        assertSame(known, LifeEvent.orUnknown(known));
    }

    /**
     * Builds an event known only by its year.
     *
     * @param year the year
     * @return the event
     */
    private static LifeEvent inYear(int year) {
        return new LifeEvent(new PartialDate(year, null, null), null);
    }

}