package io.branchly.api.tree;

import io.branchly.domain.tree.FamilyTree;

import java.time.Instant;
import java.util.UUID;

/**
 * Response body describing a tree. {@code createdAt} serializes as an ISO-8601 string through the
 * {@code Instant} adapter in {@code GsonConfiguration}.
 *
 * @param id          the tree's ID
 * @param name        the display name
 * @param description the description, or {@code null} (left out of the JSON) if none was given
 * @param createdAt   when the tree was created, in UTC
 */
public record TreeResponse(UUID id, String name, String description, Instant createdAt) {

    /**
     * Builds the response body for a tree.
     *
     * @param tree the domain tree
     * @return the response DTO
     */
    static TreeResponse from(FamilyTree tree) {
        return new TreeResponse(
                tree.treeID().id(),
                tree.name(),
                tree.description(),
                tree.createdAt());
    }

}
