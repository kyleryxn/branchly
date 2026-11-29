package io.branchly.domain.place;

/**
 * The years something was true, inclusive at both ends. A missing end is open: {@code from 1832} has no
 * end yet, and {@code to 1832} has no known start.
 *
 * @param from the first year, or {@code null} if open
 * @param to   the last year, or {@code null} if open (still true today)
 */
public record YearRange(Integer from, Integer to) {

    /** A range with no ends: true in every year. */
    public static final YearRange ALWAYS = new YearRange(null, null);

    /**
     * Creates a year range.
     *
     * @param from the first year, or {@code null} if open
     * @param to   the last year, or {@code null} if open
     * @throws IllegalArgumentException if both ends are set and {@code from} is after {@code to}
     */
    public YearRange {
        if (from != null && to != null && from > to) {
            throw new IllegalArgumentException("Year range starts in " + from + " but ends in " + to + ".");
        }
    }

    /**
     * Checks whether the range has at least one end.
     *
     * @return {@code true} unless this is {@link #ALWAYS}
     */
    public boolean isBounded() {
        return from != null || to != null;
    }

    /**
     * Checks whether the range is still true today, meaning it has no end year.
     *
     * @return {@code true} if {@code to} is open
     */
    public boolean isCurrent() {
        return to == null;
    }

    /**
     * Checks whether a year falls in the range.
     *
     * @param year the year
     * @return {@code true} if {@code year} is between the ends, inclusive
     */
    public boolean contains(int year) {
        return (from == null || year >= from) && (to == null || year <= to);
    }

    /**
     * Checks whether two ranges share at least one year.
     *
     * @param other the other range
     * @return {@code true} if some year is in both ranges
     */
    public boolean overlaps(YearRange other) {
        boolean startsBeforeOtherEnds = from == null || other.to == null || from <= other.to;
        boolean otherStartsBeforeThisEnds = other.from == null || to == null || other.from <= to;

        return startsBeforeOtherEnds && otherStartsBeforeThisEnds;
    }

}
