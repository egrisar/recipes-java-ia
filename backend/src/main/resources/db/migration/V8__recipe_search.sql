-- Lot 4 (PR 2) : recherche insensible aux accents. Le nom normalisé est recalculé à chaque enregistrement.
-- Pour les recettes existantes, la normalisation se limite à la casse (aucune donnée de production à ce stade).

ALTER TABLE recipes ADD COLUMN search_name VARCHAR(150) NOT NULL DEFAULT '';
UPDATE recipes SET search_name = lower(name);
ALTER TABLE recipes ALTER COLUMN search_name DROP DEFAULT;
CREATE INDEX idx_recipes_owner_search ON recipes (owner_user_id, search_name);
