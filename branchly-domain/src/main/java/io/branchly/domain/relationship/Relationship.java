package io.branchly.domain.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;

import java.util.Objects;

/**
 * An immutable edge between two people in the same tree.
 *
 * <p>For {@link RelationshipType#PARENT_CHILD}, person A is the parent and person B the child. For
 * {@link RelationshipType#PARTNER}, the IDs are stored in sorted order so each partnership has exactly
 * one representation. Create edges with {@link #parentChild} or {@link #partner}.
 *
 * @param relationshipID        the relationship's identifier
 * @param treeId    the tree the edge belongs to
 * @param personAId the parent, or the lower-ordered partner
 * @param personBId the child, or the higher-ordered partner
 * @param type      the kind of relationship
 */
public record Relationship(
        RelationshipID relationshipID,
        TreeID treeId,
        PersonID personAId,
        PersonID personBId,
        RelationshipType type
) {

    /**
     * Creates a relationship edge. Prefer {@link #parentChild} or {@link #partner}.
     *
     * @param relationshipID        the relationship's identifier
     * @param treeId    the tree the edge belongs to
     * @param personAId the parent (for {@code PARENT_CHILD}) or the lower-ordered partner (for {@code PARTNER})
     * @param personBId the child (for {@code PARENT_CHILD}) or the higher-ordered partner (for {@code PARTNER})
     * @param type      the kind of relationship
     * @throws NullPointerException     if any argument is null
     * @throws IllegalArgumentException if both endpoints are the same person, or partner endpoints aren't in canonical order
     */
    public Relationship {
        Objects.requireNonNull(relationshipID, "Relationship ID must not be null");
        Objects.requireNonNull(treeId, "Tree ID must not be null");
        Objects.requireNonNull(personAId, "Person A ID must not be null");
        Objects.requireNonNull(personBId, "Person B ID must not be null");
        Objects.requireNonNull(type, "Relationship type must not be null");

        if (personAId.equals(personBId)) {
            throw new IllegalArgumentException("Person " + personAId.id() + " can't be related to themselves");
        }

        if (type == RelationshipType.PARTNER && personAId.compareTo(personBId) > 0) {
            throw new IllegalArgumentException(
                "Partner IDs must be in sorted order; create partnerships with Relationship.partner(...)");
        }
    }

    /**
     * Creates a directed parent-to-child edge. A is always the parent and B always the child.
     *
     * @param id       the relationship's identifier
     * @param treeId   the tree the edge belongs to
     * @param parentId the parent
     * @param childId  the child
     * @return the new relationship
     * @throws IllegalArgumentException if {@code parentId} equals {@code childId}
     */
    public static Relationship parentChild(RelationshipID id, TreeID treeId, PersonID parentId, PersonID childId) {
        return new Relationship(id, treeId, parentId, childId, RelationshipType.PARENT_CHILD);
    }

    /**
     * Creates a partner edge with its endpoints sorted, so Alice–John and John–Alice become the same edge.
     *
     * @param id     the relationship's identifier
     * @param treeId the tree the edge belongs to
     * @param first  one partner
     * @param second the other partner
     * @return the new relationship, with the lower-ordered ID as person A
     * @throws IllegalArgumentException if both IDs are the same person
     */
    public static Relationship partner(RelationshipID id, TreeID treeId, PersonID first, PersonID second) {
        return first.compareTo(second) <= 0
            ? new Relationship(id, treeId, first, second, RelationshipType.PARTNER)
            : new Relationship(id, treeId, second, first, RelationshipType.PARTNER);
    }

}
