package io.branchly.persistence.person;

import io.branchly.domain.person.*;
import io.branchly.domain.place.PlaceID;
import io.branchly.domain.tree.TreeID;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * JPA mapping for the {@code person} table. Kept separate from the domain {@code Person}; convert with
 * {@link #fromDomain} and {@link #toDomain}.
 */
@Entity
@Table(name = "person")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; application code uses fromDomain
public class PersonJpaEntity {

    @Id
    private UUID id;

    @Column(name = "tree_id", nullable = false, updatable = false)
    private UUID treeId;

    private String givenName;
    private String surname;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sex sex;

    private Integer birthYear;
    private Integer birthMonth;
    private Integer birthDay;
    private UUID birthPlaceId;
    private String birthPlaceText;
    private String birthPlaceRecorded;
    private Integer deathYear;
    private Integer deathMonth;
    private Integer deathDay;
    private UUID deathPlaceId;
    private String deathPlaceText;
    private String deathPlaceRecorded;

    /**
     * Copies a domain person into a new entity, splitting each partial date into year, month,
     * and day columns, and each place into its ID, typed, and recorded columns.
     *
     * @param person the domain person
     * @return an entity ready to persist
     */
    static PersonJpaEntity fromDomain(Person person) {
        var entity = new PersonJpaEntity();

        entity.id = person.personID().id();
        entity.treeId = person.treeId().id();
        entity.givenName = person.name().givenName();
        entity.surname = person.name().surname();
        entity.sex = person.sex();

        if (person.birthDate() != null) {
            entity.birthYear = person.birthDate().year();
            entity.birthMonth = person.birthDate().month();
            entity.birthDay = person.birthDate().day();
        }

        if (person.deathDate() != null) {
            entity.deathYear = person.deathDate().year();
            entity.deathMonth = person.deathDate().month();
            entity.deathDay = person.deathDate().day();
        }

        if (person.birthPlace() != null) {
            entity.birthPlaceId = idOf(person.birthPlace().placeId());
            entity.birthPlaceText = person.birthPlace().text();
            entity.birthPlaceRecorded = person.birthPlace().recorded();
        }

        if (person.deathPlace() != null) {
            entity.deathPlaceId = idOf(person.deathPlace().placeId());
            entity.deathPlaceText = person.deathPlace().text();
            entity.deathPlaceRecorded = person.deathPlace().recorded();
        }

        return entity;
    }

    /**
     * Rebuilds the domain person, running all of its validation again.
     *
     * @return the domain person
     */
    Person toDomain() {
        return new Person(
                new PersonID(id),
                new TreeID(treeId),
                new PersonName(givenName, surname),
                sex,
                toPartialDate(birthYear, birthMonth, birthDay),
                toEventPlace(birthPlaceId, birthPlaceText, birthPlaceRecorded),
                toPartialDate(deathYear, deathMonth, deathDay),
                toEventPlace(deathPlaceId, deathPlaceText, deathPlaceRecorded));
    }

    /**
     * Reassembles a partial date from its columns.
     *
     * @param year  the year column, or {@code null}
     * @param month the month column, or {@code null}
     * @param day   the day column, or {@code null}
     * @return the partial date, or {@code null} if no year was stored
     */
    private static PartialDate toPartialDate(Integer year, Integer month, Integer day) {
        return year == null ? null : new PartialDate(year, month, day);
    }

    /**
     * Unwraps an optional place ID for its column.
     *
     * @param placeId the place ID, or {@code null}
     * @return the UUID, or {@code null} if {@code placeId} is null
     */
    private static UUID idOf(PlaceID placeId) {
        return placeId == null ? null : placeId.id();
    }

    /**
     * Reassembles an event place from its three columns.
     *
     * @param id       the present-day place ID column, or {@code null}
     * @param text     the present-day typed text column, or {@code null}
     * @param recorded the as-recorded text column, or {@code null}
     * @return the event place, or {@code null} if nothing was stored
     */
    private static EventPlace toEventPlace(UUID id, String text, String recorded) {
        if (id == null && text == null && recorded == null) {
            return null;
        }

        return new EventPlace(id == null ? null : new PlaceID(id), text, recorded);
    }

}
