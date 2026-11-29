package io.branchly.domain.person;

/** A person's sex as recorded in the sources. */
public enum Sex {
    MALE,
    FEMALE,

    /** Not recorded, or not known yet. The default for new people. */
    UNKNOWN
}
