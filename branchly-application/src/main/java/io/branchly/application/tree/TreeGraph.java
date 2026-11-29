package io.branchly.application.tree;

import io.branchly.domain.person.Person;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.tree.FamilyTree;

import java.util.List;

/**
 * A tree with all of its people and relationships.
 *
 * @param tree          the tree
 * @param people        every person in the tree
 * @param relationships every relationship in the tree
 */
public record TreeGraph(FamilyTree tree, List<Person> people, List<Relationship> relationships) {

}
