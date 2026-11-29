package io.branchly.api.tree;

/**
 * Request body for {@code POST /api/v1/trees}.
 *
 * @param name        the display name; must not be blank
 * @param description an optional description, or {@code null}
 */
public record CreateTreeRequest(String name, String description) {
}
