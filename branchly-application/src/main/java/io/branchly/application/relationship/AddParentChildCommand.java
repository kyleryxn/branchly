package io.branchly.application.relationship;

import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;

/**
 * Request to make one person the parent of another in a tree.
 *
 * @param treeId   the tree to change
 * @param parentId the person who becomes the parent
 * @param childId  the person who becomes the child
 */
public record AddParentChildCommand(TreeID treeId, PersonID parentId, PersonID childId) {
}
