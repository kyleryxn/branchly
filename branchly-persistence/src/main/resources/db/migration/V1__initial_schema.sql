CREATE TABLE family_tree (
    id          uuid         PRIMARY KEY,
    name        varchar(200) NOT NULL CHECK (btrim(name) <> ''),
    description text,
    created_at  timestamptz  NOT NULL
);

CREATE TABLE person (
    id          uuid PRIMARY KEY,
    tree_id     uuid NOT NULL REFERENCES family_tree (id) ON DELETE CASCADE,
    given_name  varchar(200),
    surname     varchar(200),
    sex         varchar(7)   NOT NULL DEFAULT 'UNKNOWN',
    birth_year  integer,
    birth_month integer,
    birth_day   integer,
    death_year  integer,
    death_month integer,
    death_day   integer,
    CONSTRAINT ck_person_has_name
        CHECK (given_name IS NOT NULL OR surname IS NOT NULL),
    CONSTRAINT ck_person_sex
        CHECK (sex IN ('MALE', 'FEMALE', 'UNKNOWN')),
    CONSTRAINT ck_person_birth_precision
        CHECK ((birth_month IS NULL OR birth_year IS NOT NULL) AND (birth_day IS NULL OR birth_month IS NOT NULL)),
    CONSTRAINT ck_person_death_precision
        CHECK ((death_month IS NULL OR death_year IS NOT NULL) AND (death_day IS NULL OR death_month IS NOT NULL)),
    -- Target for the composite foreign keys below.
    CONSTRAINT uq_person_tree_id UNIQUE (tree_id, id)
);

CREATE TABLE relationship (
    id          uuid        PRIMARY KEY,
    tree_id     uuid        NOT NULL,
    person_a_id uuid        NOT NULL,
    person_b_id uuid        NOT NULL,
    type        varchar(20) NOT NULL,
    CONSTRAINT ck_relationship_type     CHECK (type IN ('PARENT_CHILD', 'PARTNER')),
    CONSTRAINT ck_relationship_not_self CHECK (person_a_id <> person_b_id),
    CONSTRAINT ck_partner_canonical     CHECK (type <> 'PARTNER' OR person_a_id < person_b_id),
    CONSTRAINT uq_relationship_edge     UNIQUE (tree_id, type, person_a_id, person_b_id),
    CONSTRAINT fk_relationship_person_a FOREIGN KEY (tree_id, person_a_id)
        REFERENCES person (tree_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_relationship_person_b FOREIGN KEY (tree_id, person_b_id)
        REFERENCES person (tree_id, id) ON DELETE CASCADE
);

CREATE INDEX ix_relationship_person_a ON relationship (tree_id, person_a_id);
CREATE INDEX ix_relationship_person_b ON relationship (tree_id, person_b_id);