package io.branchly.domain.port;

import io.branchly.domain.tree.FamilyTree;
import io.branchly.domain.tree.TreeID;

import java.util.Optional;

/**
 * Storage port for {@link FamilyTree}s. Defined in the domain and implemented by the persistence module.
 */
public interface FamilyTreeRepository {

    /**
     * Finds a tree by its ID.
     *
     * @param treeID the tree's identifier
     * @return the tree, or empty if none exists
     */
    Optional<FamilyTree> findById(TreeID treeID);

    /**
     * Inserts or updates a tree.
     *
     * @param tree the tree to save
     * @return the saved tree
     */
    FamilyTree save(FamilyTree tree);

    /**
     * Deletes a tree and, through cascades, its people and relationships. Other trees are untouched.
     *
     * @param treeID the tree's identifier
     */
    void delete(TreeID treeID);

    /**
     * Loads a tree and locks its row ({@code SELECT ... FOR UPDATE}) until the current transaction ends.
     * Every change to parent-child edges must take this lock first.
     *
     * @param treeID the tree's identifier
     * @return the locked tree, or empty if none exists
     */
    Optional<FamilyTree> lockForUpdate(TreeID treeID);

}
