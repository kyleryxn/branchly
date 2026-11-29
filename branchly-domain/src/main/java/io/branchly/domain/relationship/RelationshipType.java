package io.branchly.domain.relationship;

/** The kind of edge between two people. */
public enum RelationshipType {

    /** A directed edge: person A is the parent of person B. */
    PARENT_CHILD,

    /** An undirected partnership, stored with the two IDs in sorted order. */
    PARTNER
}
