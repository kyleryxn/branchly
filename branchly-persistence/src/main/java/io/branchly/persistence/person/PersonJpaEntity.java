package io.branchly.persistence.person;

import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.person.PersonName;
import io.branchly.domain.person.Sex;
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

    @Embedded
    @AttributeOverride(name = "year", column = @Column(name = "birth_year"))
    @AttributeOverride(name = "month", column = @Column(name = "birth_month"))
    @AttributeOverride(name = "day", column = @Column(name = "birth_day"))
    @AttributeOverride(name = "placeId", column = @Column(name = "birth_place_id"))
    @AttributeOverride(name = "placeText", column = @Column(name = "birth_place_text"))
    @AttributeOverride(name = "placeRecorded", column = @Column(name = "birth_place_recorded"))
    private LifeEventEmbeddable birth;

    @Embedded
    @AttributeOverride(name = "year", column = @Column(name = "death_year"))
    @AttributeOverride(name = "month", column = @Column(name = "death_month"))
    @AttributeOverride(name = "day", column = @Column(name = "death_day"))
    @AttributeOverride(name = "placeId", column = @Column(name = "death_place_id"))
    @AttributeOverride(name = "placeText", column = @Column(name = "death_place_text"))
    @AttributeOverride(name = "placeRecorded", column = @Column(name = "death_place_recorded"))
    private LifeEventEmbeddable death;

    /**
     * Copies a domain person into a new entity.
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
        entity.birth = LifeEventEmbeddable.fromDomain(person.birth());
        entity.death = LifeEventEmbeddable.fromDomain(person.death());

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
                LifeEventEmbeddable.toDomain(birth),
                LifeEventEmbeddable.toDomain(death));
    }

}