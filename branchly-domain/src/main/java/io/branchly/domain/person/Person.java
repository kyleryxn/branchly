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
    private LifeEvent birth;
    private LifeEvent death;

    /**
     * Creates a person record in one tree.
     *
     * @param personID the person's identifier
     * @param treeId   the tree this record belongs to; never changes
     * @param name     the person's name
     * @param sex      the recorded sex; use {@link Sex#UNKNOWN} if not known
     * @param birth    when and where the person was born; {@code null} means {@link LifeEvent#UNKNOWN}
     * @param death    when and where the person died; {@code null} means {@link LifeEvent#UNKNOWN}, as for
     *                 someone still living
     * @throws NullPointerException     if {@code personID}, {@code treeId}, {@code name}, or {@code sex} is null
     * @throws IllegalArgumentException if birth is definitely after death
     */
    public Person(PersonID personID, TreeID treeId, PersonName name, Sex sex, LifeEvent birth, LifeEvent death) {
        this.personID = Objects.requireNonNull(personID, "Person ID must not be null");
        this.treeId = Objects.requireNonNull(treeId, "Tree ID must not be null");
        this.name = Objects.requireNonNull(name, "Name must not be null");
        this.sex = Objects.requireNonNull(sex, "Sex must not be null; use Sex.UNKNOWN if it isn't known");
        updateLifeEvents(birth, death);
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
     * @param newSex the new sex; use {@link Sex#UNKNOWN} if not known
     * @throws NullPointerException if {@code newSex} is null
     */
    public void updateSex(Sex newSex) {
        this.sex = Objects.requireNonNull(newSex, "Sex must not be null; use Sex.UNKNOWN if it isn't known");
    }

    /**
     * Replaces the birth and the death, checking their dates against each other.
     *
     * <p>Dates are compared as ranges, so a birth in 1890 and a death in March 1890 are allowed.
     * Only a birth whose earliest possible day falls after death's latest possible day is rejected.
     * Places can't contradict each other, so they aren't checked.
     *
     * @param newBirth when and where the person was born; {@code null} means {@link LifeEvent#UNKNOWN}
     * @param newDeath when and where the person died; {@code null} means {@link LifeEvent#UNKNOWN}
     * @throws IllegalArgumentException if birth is definitely after death
     */
    public void updateLifeEvents(LifeEvent newBirth, LifeEvent newDeath) {
        LifeEvent birthOrUnknown = LifeEvent.orUnknown(newBirth);
        LifeEvent deathOrUnknown = LifeEvent.orUnknown(newDeath);

        if (birthOrUnknown.isDefinitelyAfter(deathOrUnknown)) {
            throw new IllegalArgumentException("Birth (no earlier than " + birthOrUnknown.date().earliest()
                + ") is after death (no later than " + deathOrUnknown.date().latest() + ")");
        }

        this.birth = birthOrUnknown;
        this.death = deathOrUnknown;
    }

}