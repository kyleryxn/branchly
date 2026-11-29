package io.branchly.application.relationship;

import io.branchly.domain.person.PersonID;

/**
 * Thrown when a relationship being added already exists. The API maps it to {@code 409 Conflict}.
 */
public class DuplicateRelationshipException extends RuntimeException {

    /**
     * Creates the exception for a parent-child edge that already exists.
     *
     * @param parentId the parent in the existing edge
     * @param childId  the child in the existing edge
     */
    public DuplicateRelationshipException(PersonID parentId, PersonID childId) {
        super("Person " + parentId.id() + " is already a parent of " + childId.id());
    }

}
