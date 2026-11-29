package io.branchly.api.relationship;

import io.branchly.domain.relationship.Relationship;
import io.branchly.domain.relationship.RelationshipType;

import java.util.UUID;

/**
 * Response body describing a relationship.
 *
 * @param id        the relationship's ID
 * @param type      the kind of relationship
 * @param personAId the parent, or the lower-ordered partner
 * @param personBId the child, or the higher-ordered partner
 */
public record RelationshipResponse(UUID id, RelationshipType type, UUID personAId, UUID personBId) {

    /**
     * Builds the response body for a relationship.
     *
     * @param relationship the domain relationship
     * @return the response DTO
     */
    public static RelationshipResponse from(Relationship relationship) {
        return new RelationshipResponse(
                relationship.relationshipID().id(),
                relationship.type(),
                relationship.personAId().id(),
                relationship.personBId().id());
    }

}
