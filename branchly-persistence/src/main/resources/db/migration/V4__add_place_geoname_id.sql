-- A place imported from GeoNames remembers its GeoNames ID, so the same entry is only imported once.
-- Hand-entered places have none; a unique index still allows any number of NULLs.
ALTER TABLE place
    ADD COLUMN geoname_id bigint;

CREATE UNIQUE INDEX ux_place_geoname_id ON place (geoname_id);
