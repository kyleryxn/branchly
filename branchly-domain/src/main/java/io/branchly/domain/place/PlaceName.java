package io.branchly.domain.place;

import java.util.regex.Pattern;

/**
 * One name for a place, in one language, optionally for certain years.
 *
 * <p>A name without years is another name the place goes by, such as Hermannstadt (German) for Sibiu.
 * A name with years is what the place was called then, and is shown for events in those years.
 *
 * @param name     the name; trimmed, never blank
 * @param language an IETF language tag such as {@code el}, {@code ro}, or {@code de}, or {@code null} if unknown
 * @param years    when the name was in use; {@link YearRange#ALWAYS} if not tied to particular years
 */
public record PlaceName(String name, String language, YearRange years) {

    /** The longest name accepted; matches the {@code varchar} columns in the database. */
    public static final int MAX_LENGTH = 200;

    /** A language subtag of two or three letters, then optional subtags: {@code el}, {@code de-AT}, {@code sr-Latn}. */
    private static final Pattern LANGUAGE_TAG = Pattern.compile("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*");

    /**
     * Creates a place name, trimming the name and language.
     *
     * @param name     the name
     * @param language a language tag, or {@code null}/blank if unknown
     * @param years    when the name was in use, or {@code null} if not tied to particular years
     * @throws IllegalArgumentException if the name is missing, blank, or too long, or the language isn't a tag
     */
    public PlaceName {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A place name must not be blank");
        }

        name = name.trim();

        if (name.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "A place name must be at most " + MAX_LENGTH + " characters, but was " + name.length());
        }

        if (language == null || language.isBlank()) {
            language = null;
        } else {
            language = language.trim();

            if (!LANGUAGE_TAG.matcher(language).matches()) {
                throw new IllegalArgumentException(
                        "Language must be a language tag such as \"el\" or \"de-AT\", but was \"" + language + "\"");
            }
        }

        if (years == null) {
            years = YearRange.ALWAYS;
        }
    }

}
