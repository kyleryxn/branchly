package io.branchly.persistence.person;

import io.branchly.domain.person.EventPlace;
import io.branchly.domain.person.LifeEvent;
import io.branchly.domain.person.PartialDate;
import io.branchly.domain.place.PlaceID;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * The columns of one life event on the {@code person} row: the date split into year, month, and day, and
 * the place split into its gazetteer ID, typed text, and recorded text. {@link PersonJpaEntity} embeds it
 * once per event and gives each copy its own column names, such as {@code birth_year} and
 * {@code death_year}.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; application code uses fromDomain
class LifeEventEmbeddable {
    private Integer year;
    private Integer month;
    private Integer day;
    private UUID placeId;
    private String placeText;
    private String placeRecorded;

    /**
     * Copies a domain event into its columns; an unknown date or place leaves its columns empty.
     *
     * @param event the domain event
     * @return the columns
     */
    static LifeEventEmbeddable fromDomain(LifeEvent event) {
        var columns = new LifeEventEmbeddable();

        if (event.date() != null) {
            columns.year = event.date().year();
            columns.month = event.date().month();
            columns.day = event.date().day();
        }

        if (event.place() != null) {
            columns.placeId = event.place().isLinked() ? event.place().placeId().id() : null;
            columns.placeText = event.place().text();
            columns.placeRecorded = event.place().recorded();
        }

        return columns;
    }

    /**
     * Rebuilds the domain event from its columns, running the date's and place's validation again.
     *
     * <p>Hibernate loads an embedded value whose columns are all empty as {@code null}, so this is static and
     * accepts that.
     *
     * @param columns the columns, or {@code null} if they were all empty
     * @return the domain event; {@link LifeEvent#UNKNOWN} if nothing was stored
     */
    static LifeEvent toDomain(LifeEventEmbeddable columns) {
        if (columns == null) {
            return LifeEvent.UNKNOWN;
        }

        return new LifeEvent(columns.toPartialDate(), columns.toEventPlace());
    }

    /**
     * Reassembles the date from its columns.
     *
     * @return the date, or {@code null} if no year was stored
     */
    private PartialDate toPartialDate() {
        return year == null ? null : new PartialDate(year, month, day);
    }

    /**
     * Reassembles the place from its columns.
     *
     * @return the place, or {@code null} if none of its columns were stored
     */
    private EventPlace toEventPlace() {
        if (placeId == null && placeText == null && placeRecorded == null) {
            return null;
        }

        return new EventPlace(placeId == null ? null : new PlaceID(placeId), placeText, placeRecorded);
    }
}