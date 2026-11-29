package io.branchly.domain.port;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipType;
import io.branchly.domain.tree.TreeID;

import java.util.List;

/**
 * Storage port for {@link Relationship} edges. Defined in the domain and implemented by the persistence module.
 */
public interface RelationshipRepository {

    /**
     * Checks whether an identical edge already exists.
     *
     * @param treeId    the tree to look in
     * @param type      the kind of relationship
     * @param personAId the parent, or the lower-ordered partner
     * @param personBId the child, or the higher-ordered partner
     * @return {@code true} if the edge exists
     */
    boolean exists(TreeID treeId, RelationshipType type, PersonID personAId, PersonID personBId);

    /**
     * Lists every relationship in a tree.
     *
     * @param treeId the tree's identifier
     * @return the tree's relationships; empty if it has none
     */
    List<Relationship> findByTree(TreeID treeId);

    /**
     * Inserts a relationship.
     *
     * @param relationship the edge to save
     * @return the saved edge
     */
    Relationship save(Relationship relationship);

}
