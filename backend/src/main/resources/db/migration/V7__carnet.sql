-- Lot 4 (PR 1) : recettes préférées (propres recettes marquées) et notes personnelles.
-- Une préférée n'est possible que sur sa propre recette : un simple indicateur suffit.
-- Les favoris de recettes d'autres membres (lot 6) feront l'objet d'une table dédiée.

ALTER TABLE recipes ADD COLUMN preferred BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE personal_notes (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    recipe_id  BIGINT       NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    content    VARCHAR(5000) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_personal_notes_user_recipe UNIQUE (user_id, recipe_id)
);
