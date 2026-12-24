-- Lot 6 (PR 4) : favoris communautaires. Une référence vers une recette publique d'un autre membre,
-- jamais une copie (F19). Supprimée si la recette n'est plus publique (F20) ou si le compte est purgé (F4).

CREATE TABLE favorites (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    recipe_id  BIGINT      NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_favorites_user_recipe UNIQUE (user_id, recipe_id)
);

CREATE INDEX idx_favorites_user ON favorites (user_id, created_at DESC);
