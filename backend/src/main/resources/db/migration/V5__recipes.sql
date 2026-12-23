-- Lot 3 (PR 2) : recettes. Visibilité PRIVATE uniquement pour l'instant (publication au lot 6).
-- Pas de contrainte d'unicité sur display_order : la cohérence est assurée par le service,
-- ce qui permet de remplacer le contenu d'une recette en une seule transaction.

CREATE TABLE recipes (
    id                  BIGSERIAL PRIMARY KEY,
    public_id           UUID         NOT NULL UNIQUE,
    owner_user_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name                VARCHAR(150) NOT NULL,
    description         VARCHAR(2000),
    photo_key           VARCHAR(255),
    preparation_minutes INTEGER CHECK (preparation_minutes >= 0),
    cooking_minutes     INTEGER CHECK (cooking_minutes >= 0),
    resting_minutes     INTEGER CHECK (resting_minutes >= 0),
    servings            INTEGER      NOT NULL CHECK (servings BETWEEN 1 AND 50),
    difficulty          VARCHAR(10)  NOT NULL CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    visibility          VARCHAR(20)  NOT NULL DEFAULT 'PRIVATE' CHECK (visibility IN ('PRIVATE', 'UNLISTED', 'PUBLIC')),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_recipes_owner ON recipes (owner_user_id, updated_at DESC);

CREATE TABLE recipe_categories (
    recipe_id   BIGINT NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories (id),
    PRIMARY KEY (recipe_id, category_id)
);

CREATE TABLE recipe_ingredients (
    id            BIGSERIAL PRIMARY KEY,
    recipe_id     BIGINT        NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    ingredient_id BIGINT        NOT NULL REFERENCES ingredients (id),
    quantity      NUMERIC(10, 3),
    unit_id       BIGINT REFERENCES units (id),
    note          VARCHAR(200),
    display_order INTEGER       NOT NULL
);

CREATE INDEX idx_recipe_ingredients_recipe ON recipe_ingredients (recipe_id);

CREATE TABLE recipe_steps (
    id            BIGSERIAL PRIMARY KEY,
    recipe_id     BIGINT        NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    instruction   VARCHAR(2000) NOT NULL,
    display_order INTEGER       NOT NULL
);

CREATE INDEX idx_recipe_steps_recipe ON recipe_steps (recipe_id);
