package io.branchly.domain.person;

/**
 * Something that happened in a person's life, such as a birth or a death: when it happened and where.
 *
 * <p>Either part, or both, may be unknown. An event with neither is {@link #UNKNOWN}, so a person always
 * has a birth and a death to ask about, rather than a {@code null}.
 *
 * @param date  when it happened, or {@code null} if unknown
 * @param place where it happened, or {@code null} if unknown
 */
public record LifeEvent(PartialDate date, EventPlace place) {

    /** An event with neither a date nor a place known. */
    public static final LifeEvent UNKNOWN = new LifeEvent(null, null);

    /**
     * Turns a missing event into {@link #UNKNOWN}.
     *
     * @param event the event, or {@code null}
     * @return the event, or {@link #UNKNOWN} if it was {@code null}
     */
    public static LifeEvent orUnknown(LifeEvent event) {
        return event == null ? UNKNOWN : event;
    }

    /** {@return the year it happened in, or {@code null} if the date is unknown} */
    public Integer year() {
        return date == null ? null : date.year();
    }

    /**
     * Tells whether this event must have happened after another, comparing the dates as ranges. Born in
     * 1890 and died in March 1890 could be in order, so it isn't after; born in 1891 is.
     *
     * @param other the other event
     * @return {@code true} only if both dates are known and this one's earliest day falls after the other's
     *         latest day
     */
    public boolean isDefinitelyAfter(LifeEvent other) {
        if (date == null || other.date == null) {
            return false;
        }

        return date.earliest().isAfter(other.date.latest());
    }

}
