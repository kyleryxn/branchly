package io.branchly.application.relationship;

import io.branchly.domain.person.PersonID;

/** Thrown when a parent-child edge would make someone their own ancestor. The API maps it to {@code 409 Conflict}. */
public class AncestryCycleException extends RuntimeException {

    /**
     * Creates the exception for a parent-child edge that would close a cycle.
     *
     * @param parentId the proposed parent
     * @param childId  the proposed child, who is already an ancestor of {@code parentId}
     */
    public AncestryCycleException(PersonID parentId, PersonID childId) {
        super("Person " + childId.id() + " is already an ancestor of " + parentId.id()
            + ", so they can't also be their child");
    }

}
