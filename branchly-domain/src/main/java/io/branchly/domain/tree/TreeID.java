package io.branchly.domain.tree;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies a {@link FamilyTree}. Wraps a UUID so the compiler stops a tree ID from being passed
 * where a person or relationship ID belongs.
 *
 * @param id the underlying UUID
 */
public record TreeID(UUID id) {

    /**
     * Creates a tree ID.
     *
     * @param id the underlying UUID
     * @throws NullPointerException if {@code relationshipID} is null
     */
    public TreeID {
        Objects.requireNonNull(id, "Tree ID must not be null");
    }

    /**
     * Generates a new, random tree ID.
     *
     * @return a tree ID backed by a random (version 4) UUID
     */
    public static TreeID newId() {
        return new TreeID(UUID.randomUUID());
    }

}
