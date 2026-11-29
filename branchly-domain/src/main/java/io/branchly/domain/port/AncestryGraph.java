package io.branchly.domain.port;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;

/**
 * Port for ancestry queries over a tree's parent-child edges, used to reject cycles.
 */
public interface AncestryGraph {

    /**
     * Checks whether one person is an ancestor of another, following parent-child edges any number of generations.
     *
     * @param treeId     the tree to search
     * @param ancestor   the possible ancestor
     * @param descendant the possible descendant
     * @return {@code true} if {@code ancestor} is a parent, grandparent, and so on, of {@code descendant}
     */
    boolean isAncestorOf(TreeID treeId, PersonID ancestor, PersonID descendant);

}
