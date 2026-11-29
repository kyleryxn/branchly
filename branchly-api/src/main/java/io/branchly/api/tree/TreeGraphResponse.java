package io.branchly.api.tree;

import io.branchly.api.person.PersonResponse;
import io.branchly.api.relationship.RelationshipResponse;
import io.branchly.application.tree.TreeGraph;
import io.branchly.domain.place.Place;
import io.branchly.domain.place.PlaceID;

import java.util.List;
import java.util.Map;

/**
 * Response body for {@code GET /api/v1/trees/{treeId}/graph}.
 *
 * @param people        every person in the tree
 * @param relationships every relationship in the tree
 */
public record TreeGraphResponse(List<PersonResponse> people, List<RelationshipResponse> relationships) {

    /**
     * Builds the response body for a tree's graph.
     *
     * @param graph  the tree's people and relationships
     * @param places every place, by ID, to format people's places with
     * @return the response DTO
     */
    static TreeGraphResponse from(TreeGraph graph, Map<PlaceID, Place> places) {
        return new TreeGraphResponse(
                graph.people().stream().map(person -> PersonResponse.from(person, places)).toList(),
                graph.relationships().stream().map(RelationshipResponse::from).toList());
    }

}
