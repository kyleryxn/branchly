-- The gazetteer: every place once, shared by every tree. A place's former names, other-language names,
-- and containing places live in their own tables, each optionally limited to a range of years.

CREATE TABLE place (
    id               uuid         PRIMARY KEY,
    type             varchar(20)  NOT NULL,
    primary_name     varchar(200) NOT NULL,
    primary_language varchar(35),
    CONSTRAINT ck_place_type CHECK (type IN ('COUNTRY', 'STATE', 'REGION', 'REGIONAL_UNIT', 'COUNTY', 'DISTRICT',
        'ISLAND', 'MUNICIPALITY', 'CITY', 'TOWN', 'VILLAGE', 'PARISH', 'OTHER')),
    CONSTRAINT ck_place_primary_name_not_blank CHECK (btrim(primary_name) <> '')
);

-- sort_order keeps the names in the order they were entered.
CREATE TABLE place_name (
    place_id   uuid         NOT NULL REFERENCES place (id) ON DELETE CASCADE,
    sort_order integer      NOT NULL,
    name       varchar(200) NOT NULL,
    language   varchar(35),
    year_from  integer,
    year_to    integer,
    PRIMARY KEY (place_id, sort_order),
    CONSTRAINT ck_place_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_place_name_years CHECK (year_from IS NULL OR year_to IS NULL OR year_from <= year_to)
);

-- A parent can't be deleted while a place still points at it (no ON DELETE on parent_id).
CREATE TABLE place_parent (
    place_id   uuid    NOT NULL REFERENCES place (id) ON DELETE CASCADE,
    sort_order integer NOT NULL,
    parent_id  uuid    NOT NULL REFERENCES place (id),
    year_from  integer,
    year_to    integer,
    PRIMARY KEY (place_id, sort_order),
    CONSTRAINT ck_place_parent_not_self CHECK (parent_id <> place_id),
    CONSTRAINT ck_place_parent_years CHECK (year_from IS NULL OR year_to IS NULL OR year_from <= year_to)
);

CREATE INDEX ix_place_parent_parent ON place_parent (parent_id);

-- Where each person was born and died. NULL means unknown; a place in use can't be deleted.
ALTER TABLE person
    ADD COLUMN birth_place_id uuid REFERENCES place (id),
    ADD COLUMN death_place_id uuid REFERENCES place (id);
