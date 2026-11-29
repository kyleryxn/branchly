package io.branchly.domain.person;

import io.branchly.domain.tree.TreeID;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.Objects;

/**
 * One person's record within a single family tree.
 *
 * <p>The tree it belongs to never changes. Parents, children, and partners are modelled as separate
 * {@code Relationship} edges rather than lists on this class, because a family tree is a graph.
 */
@Getter
@Accessors(fluent = true)
public class Person {
    private final PersonID personID;
    private final TreeID treeId;

    private PersonName name;
    private Sex sex;
    private PartialDate birthDate;
    private EventPlace birthPlace;
    private PartialDate deathDate;
    private EventPlace deathPlace;

    /**
     * Creates a person record in one tree.
     *
     * @param personID     the person's identifier
     * @param treeId       the tree this record belongs to; never changes
     * @param name         the person's name
     * @param sex          the recorded sex; use {@link Sex#UNKNOWN} if not known
     * @param birthDate    the birth date, or {@code null} if unknown
     * @param birthPlace   where the person was born, or {@code null} if unknown
     * @param deathDate    the death date, or {@code null} if unknown or still living
     * @param deathPlace   where the person died, or {@code null} if unknown or still living
     * @throws NullPointerException     if {@code personID}, {@code treeId}, {@code name}, or {@code sex} is null
     * @throws IllegalArgumentException if birth is definitely after death
     */
    public Person(PersonID personID, TreeID treeId, PersonName name, Sex sex,
                  PartialDate birthDate, EventPlace birthPlace, PartialDate deathDate, EventPlace deathPlace) {
        this.personID = Objects.requireNonNull(personID, "Person ID must not be null");
        this.treeId = Objects.requireNonNull(treeId, "Tree ID must not be null");
        this.name = Objects.requireNonNull(name, "Name must not be null");
        this.sex = Objects.requireNonNull(sex, "Sex must not be null; use Sex.UNKNOWN if it isn't known");
        updateLifeDates(birthDate, deathDate);
        updateLifePlaces(birthPlace, deathPlace);
    }

    /**
     * Changes the person's name.
     *
     * @param newName the new name
     * @throws NullPointerException if {@code newName} is null
     */
    public void rename(PersonName newName) {
        this.name = Objects.requireNonNull(newName, "Name must not be null");
    }

    /**
     * Changes the person's recorded sex, for example when a new source is found.
     *
     * @param newSex the new relationshipID; use {@link Sex#UNKNOWN} if not known
     * @throws NullPointerException if {@code newSex} is null
     */
    public void updateSex(Sex newSex) {
        this.sex = Objects.requireNonNull(newSex, "Sex must not be null; use Sex.UNKNOWN if it isn't known");
    }

    /**
     * Replaces both life dates, checking them against each other.
     *
     * <p>Dates are compared as ranges, so a birth in 1890 and a death in March 1890 are allowed.
     * Only a birth whose earliest possible day falls after death's latest possible day is rejected.
     *
     * @param birth the birth date, or {@code null} if unknown
     * @param death the death date, or {@code null} if unknown or still living
     * @throws IllegalArgumentException if birth is definitely after death
     */
    public void updateLifeDates(PartialDate birth, PartialDate death) {
        if (birth != null && death != null && birth.earliest().isAfter(death.latest())) {
            throw new IllegalArgumentException("Birth (no earlier than " + birth.earliest()
                + ") is after death (no later than " + death.latest() + ")");
        }

        this.birthDate = birth;
        this.deathDate = death;
    }

    /**
     * Replaces both life places. Unlike dates, places can't contradict each other, so nothing is checked.
     *
     * @param birth where the person was born, or {@code null} if unknown
     * @param death where the person died, or {@code null} if unknown or still living
     */
    public void updateLifePlaces(EventPlace birth, EventPlace death) {
        this.birthPlace = birth;
        this.deathPlace = death;
    }

}
