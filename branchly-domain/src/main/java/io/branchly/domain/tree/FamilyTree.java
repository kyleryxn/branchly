package io.branchly.domain.tree;

import lombok.Getter;
import lombok.experimental.Accessors;

import java.time.Instant;
import java.util.Objects;

/**
 * A family tree: the container that owns its own person records and relationships.
 *
 * <p>Trees are independent. The same human appearing in two trees is two separate {@code Person}
 * records, and editing one never changes the other.
 */
@Getter
@Accessors(fluent = true)
public class FamilyTree {
    private final TreeID treeID;
    private final Instant createdAt;

    private String name;
    private String description;

    /**
     * Creates a family tree.
     *
     * @param treeID      the tree's identifier
     * @param name        the display name; trimmed, and must not be blank
     * @param description an optional description, or {@code null}
     * @param createdAt   when the tree was created
     * @throws NullPointerException     if {@code relationshipID} or {@code createdAt} is null
     * @throws IllegalArgumentException if {@code name} is null or blank
     */
    public FamilyTree(TreeID treeID, String name, String description, Instant createdAt) {
        this.treeID = Objects.requireNonNull(treeID, "relationshipID must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.name = requireName(name);
        this.description = description;
    }

    /**
     * Renames the tree.
     *
     * @param newName the new display name; trimmed, and must not be blank
     * @throws IllegalArgumentException if {@code newName} is null or blank
     */
    public void rename(String newName) {
        this.name = requireName(newName);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tree name is required");
        }

        return name.trim();
    }

}
