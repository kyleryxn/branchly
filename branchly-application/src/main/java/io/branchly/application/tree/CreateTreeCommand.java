package io.branchly.application.tree;

/**
 * Request to create a family tree.
 *
 * @param name        the display name; must not be blank
 * @param description an optional description, or {@code null}
 */
public record CreateTreeCommand(String name, String description) {
}
