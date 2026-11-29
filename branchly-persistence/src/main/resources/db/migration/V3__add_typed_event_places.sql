-- A birth or death place can be typed text when the place isn't in the gazetteer yet, so what the user
-- entered is never lost. Each event has a linked place, typed text, or neither, but never both.
ALTER TABLE person
    ADD COLUMN birth_place_text varchar(200),
    ADD COLUMN death_place_text varchar(200),
    ADD CONSTRAINT ck_person_birth_place_one CHECK (birth_place_id IS NULL OR birth_place_text IS NULL),
    ADD CONSTRAINT ck_person_death_place_one CHECK (death_place_id IS NULL OR death_place_text IS NULL);
