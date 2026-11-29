package io.branchly.domain.relationship;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies a {@link Relationship}.
 *
 * @param id the underlying UUID
 */
public record RelationshipID(UUID id) {

    /**
     * Creates a relationship ID.
     *
     * @param id the underlying UUID
     * @throws NullPointerException if {@code relationshipID} is null
     */
    public RelationshipID {
        Objects.requireNonNull(id, "Relationship ID must not be null");
    }

    /**
     * Generates a new, random relationship ID.
     *
     * @return a relationship ID backed by a random (version 4) UUID
     */
    public static RelationshipID newId() {
        return new RelationshipID(UUID.randomUUID());
    }

}
