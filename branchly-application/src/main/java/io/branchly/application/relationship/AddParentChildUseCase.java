package io.branchly.application.relationship;

import io.branchly.domain.person.Person;
import io.branchly.domain.port.AncestryGraph;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.port.RelationshipRepository;
import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipID;
import io.branchly.domain.relationship.RelationshipType;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

/**
 * Adds a parent-child relationship, enforcing tree membership, no duplicates, and no ancestry cycles.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class AddParentChildUseCase {

    /**
     * Tree storage, used for the tree lock.
     */
    private final FamilyTreeRepository trees;

    /**
     * Person lookup.
     */
    private final PersonRepository people;

    /**
     * Relationship storage.
     */
    private final RelationshipRepository relationships;

    /**
     * Ancestry queries, used for cycle detection.
     */
    private final AncestryGraph ancestry;

    /**
     * Adds a parent-child edge in one transaction, holding the tree lock so concurrent requests
     * can't together create a cycle.
     *
     * @param command the tree, parent, and child
     * @return the saved relationship
     * @throws java.util.NoSuchElementException if the tree, parent, or child doesn't exist
     * @throws IllegalArgumentException         if either person belongs to another tree, or parent and child are the same person
     * @throws DuplicateRelationshipException   if the edge already exists
     * @throws AncestryCycleException           if the child is already an ancestor of the parent
     */
    @Transactional
    public Relationship handle(AddParentChildCommand command) {
        // 1. Lock the tree row; every ancestry mutation must take this lock first.
        trees.lockForUpdate(command.treeId())
                .orElseThrow(() -> new NoSuchElementException("Tree " + command.treeId().id() + " not found."));

        // 2–3. Both people exist and belong to this tree.
        Person parent = people.findById(command.parentId())
                .orElseThrow(() -> new NoSuchElementException("Parent " + command.parentId().id() + " not found."));
        Person child = people.findById(command.childId())
                .orElseThrow(() -> new NoSuchElementException("Child " + command.childId().id() + " not found."));

        if (!parent.treeId().equals(command.treeId()) || !child.treeId().equals(command.treeId())) {
            throw new IllegalArgumentException("Parent and child must both belong to tree " + command.treeId().id());
        }

        // 4. No duplicate edge (the Relationship factory rejects self-edges).
        if (relationships.exists(command.treeId(), RelationshipType.PARENT_CHILD, command.parentId(),  command.childId())) {
            throw new DuplicateRelationshipException(command.parentId(), command.childId());
        }

        // 5. No cycle: the child must not already be an ancestor of the parent.
        if (ancestry.isAncestorOf(command.treeId(), command.childId(), command.parentId())) {
            throw new AncestryCycleException(command.parentId(), command.childId());
        }

        // 6. Save; the transaction commits when the method returns.
        return relationships.save(Relationship.parentChild(
                RelationshipID.newId(), command.treeId(), command.parentId(), command.childId()
        ));
    }

}
