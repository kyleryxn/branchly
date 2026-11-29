-- How a birth or death place was recorded at the time, such as "Menites, Ottoman Empire", kept as written
-- alongside the present-day place.
ALTER TABLE person
    ADD COLUMN birth_place_recorded varchar(200),
    ADD COLUMN death_place_recorded varchar(200);
