package io.branchly.domain.person;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies a {@link Person}.
 *
 * <p>Ordered the way PostgreSQL orders {@code uuid} values, so partner relationships can be stored
 * with their endpoints sorted.
 *
 * @param id the underlying UUID
 */
public record PersonID(UUID id) implements Comparable<PersonID> {

    /**
     * Creates a person ID.
     *
     * @param id the underlying UUID
     * @throws NullPointerException if {@code relationshipID} is null
     */
    public PersonID {
        Objects.requireNonNull(id, "Person ID must not be null");
    }

    /**
     * Generates a new, random person ID.
     *
     * @return a person ID backed by a random (version 4) UUID
     */
    public static PersonID newId() {
        return new PersonID(UUID.randomUUID());
    }

    /**
     * Orders person IDs the way PostgreSQL orders {@code uuid} values, so partner endpoints
     * sorted in Java satisfy the database's ordering constraint.
     *
     * <p>Compares the canonical lowercase strings rather than using {@link UUID#compareTo},
     * which compares signed longs and can disagree with PostgreSQL's unsigned byte order.
     *
     * @param other the ID to compare with
     * @return a negative number, zero, or a positive number as this ID sorts before, equal to, or after {@code other}
     */
    @Override
    public int compareTo(PersonID other) {
        return id.toString().compareTo(other.id.toString());
    }

}
