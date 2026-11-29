package io.branchly.domain.port;

import io.branchly.domain.person.Person;
import io.branchly.domain.person.PersonID;
import io.branchly.domain.tree.TreeID;

import java.util.List;
import java.util.Optional;

/**
 * Storage port for {@link Person} records. Defined in the domain and implemented by the persistence module.
 */
public interface PersonRepository {

    /**
     * Finds a person by their ID.
     *
     * @param personID the person's identifier
     * @return the person, or empty if none exists
     */
    Optional<Person> findById(PersonID personID);

    /**
     * Lists every person in a tree.
     *
     * @param treeID the tree's identifier
     * @return the tree's people; empty if it has none
     */
    List<Person> findByTree(TreeID treeID);

    /**
     * Inserts or updates a person.
     *
     * @param person the person to save
     * @return the saved person
     */
    Person save(Person person);

    /**
     * Deletes a person and their relationships, leaving everyone else in the tree untouched.
     *
     * @param personID the person's identifier
     */
    void delete(PersonID personID);
}
