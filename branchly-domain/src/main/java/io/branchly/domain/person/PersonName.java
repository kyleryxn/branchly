package io.branchly.domain.person;

/**
 * A person's name as recorded in one tree. Either part may be unknown, since historic records often
 * hold only one, but not both.
 *
 * @param givenName  the given (first) name, or {@code null} if unknown
 * @param surname the family name (surname), or {@code null} if unknown
 */
public record PersonName(String givenName, String surname) {

    /**
     * Creates a name, trimming both parts and treating blank parts as unknown ({@code null}).
     *
     * @param givenName  the given (first) name, or {@code null}/blank if unknown
     * @param surname the family name (surname), or {@code null}/blank if unknown
     * @throws IllegalArgumentException if both parts are unknown
     */
    public PersonName {
        givenName = normalize(givenName);
        surname = normalize(surname);

        if (givenName == null && surname == null) {
            throw new IllegalArgumentException("A person needs a given name, a family name, or both");
        }
    }

    /**
     * Trims a name part, mapping {@code null} or blank input to {@code null}.
     *
     * @param s the raw name part
     * @return the trimmed relationshipID, or {@code null} if nothing was given
     */
    private static String normalize(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }

        return s.trim();
    }

}
