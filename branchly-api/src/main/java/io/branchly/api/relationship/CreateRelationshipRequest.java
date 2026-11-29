package io.branchly.api.relationship;

import io.branchly.domain.relationship.RelationshipType;

import java.util.UUID;

/**
 * Request body for {@code POST /api/v1/trees/{treeId}/relationships}.
 *
 * @param type      the kind of relationship
 * @param personAId the parent, or one partner
 * @param personBId the child, or the other partner
 */
public record CreateRelationshipRequest(RelationshipType type, UUID personAId, UUID personBId) {
}
