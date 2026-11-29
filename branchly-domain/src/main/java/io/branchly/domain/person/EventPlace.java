package io.branchly.domain.person;

import io.branchly.domain.place.PlaceID;

/**
 * Where a life event happened, in two parts that can each be known on their own:
 *
 * <ul>
 *   <li>the <em>present-day</em> place: either a place in the gazetteer, or text typed in before the place
 *       was added there, never both;</li>
 *   <li>the place <em>as recorded</em>: free text for how the place read at the time or in the source, such
 *       as "Menites, Ottoman Empire".</li>
 * </ul>
 *
 * At least one of the three is set.
 *
 * @param placeId  the present-day gazetteer place, or {@code null}
 * @param text     the present-day place as typed, or {@code null}; never set together with {@code placeId}
 * @param recorded the place as recorded at the time, or {@code null}
 */
public record EventPlace(PlaceID placeId, String text, String recorded) {

    /** The longest typed or recorded place accepted; matches the {@code varchar} columns in the database. */
    public static final int MAX_TEXT_LENGTH = 200;

    /**
     * Checks the parts and tidies the text.
     *
     * @throws IllegalArgumentException if both a place ID and typed text are set, nothing is set, or some text
     *                                  is blank or too long
     */
    public EventPlace {
        text = tidy(text, "A typed place");
        recorded = tidy(recorded, "A recorded place");

        if (placeId != null && text != null) {
            throw new IllegalArgumentException("A present-day place is either a linked place or typed text, not both");
        }

        if (placeId == null && text == null && recorded == null) {
            throw new IllegalArgumentException("An event place needs a present-day place, a recorded place, or both");
        }
    }

    /**
     * Creates an event place linked to the gazetteer.
     *
     * @param placeId the place
     * @return the event place
     * @throws IllegalArgumentException if {@code placeId} is null
     */
    public static EventPlace linked(PlaceID placeId) {
        if (placeId == null) {
            throw new IllegalArgumentException("A linked place needs a place ID");
        }

        return new EventPlace(placeId, null, null);
    }

    /**
     * Creates an event place from typed text, not yet linked to the gazetteer.
     *
     * @param text the place as typed
     * @return the event place
     * @throws IllegalArgumentException if {@code text} is null, blank, or too long
     */
    public static EventPlace typed(String text) {
        if (text == null) {
            throw new IllegalArgumentException("A typed place must not be null");
        }

        return new EventPlace(null, text, null);
    }

    /**
     * Creates an event place known only as recorded, with no present-day place yet.
     *
     * @param recorded the place as recorded
     * @return the event place
     * @throws IllegalArgumentException if {@code recorded} is null, blank, or too long
     */
    public static EventPlace asRecorded(String recorded) {
        if (recorded == null) {
            throw new IllegalArgumentException("A recorded place must not be null");
        }

        return new EventPlace(null, null, recorded);
    }

    /**
     * Copies this place with how it was recorded.
     *
     * @param newRecorded the place as recorded
     * @return the copy
     * @throws IllegalArgumentException if {@code newRecorded} is blank or too long
     */
    public EventPlace withRecorded(String newRecorded) {
        return new EventPlace(placeId, text, newRecorded);
    }

    /** {@return whether the present-day place is linked to the gazetteer} */
    public boolean isLinked() {
        return placeId != null;
    }

    /**
     * Trims optional text and checks it isn't blank or too long.
     *
     * @param value the text, or {@code null}
     * @param what  what the text is, for the error message
     * @return the trimmed text, or {@code null}
     * @throws IllegalArgumentException if the text is blank or too long
     */
    private static String tidy(String value, String what) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();

        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(what + " must not be blank");
        }

        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException(
                    what + " must be at most " + MAX_TEXT_LENGTH + " characters, but was " + trimmed.length());
        }

        return trimmed;
    }

}
