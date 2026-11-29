package io.branchly.application.person;

import io.branchly.domain.person.Person;
import io.branchly.domain.port.FamilyTreeRepository;
import io.branchly.domain.port.PersonRepository;
import io.branchly.domain.tree.TreeID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Lists the people in one tree.
 *
 * <p>Has no Spring stereotype; {@code branchly-app} registers it as a bean.
 */
@RequiredArgsConstructor
public class ListPeopleUseCase {

    /** Tree lookup, to check the tree exists. */
    private final FamilyTreeRepository trees;

    /** Person storage. */
    private final PersonRepository people;

    /**
     * Lists every person in a tree.
     *
     * <p>The tree is checked first so an unknown tree is a 404, not an empty list.
     *
     * @param treeID the tree's identifier
     * @return the tree's people; empty if it has none
     * @throws NoSuchElementException if the tree doesn't exist
     */
    @Transactional(readOnly = true)
    public List<Person> handle(TreeID treeID) {
        if (trees.findById(treeID).isEmpty()) {
            throw new NoSuchElementException("Tree " + treeID.id() + " not found.");
        }

        return people.findByTree(treeID);
    }

}
