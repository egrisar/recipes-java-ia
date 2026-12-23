-- Lot 3 (PR 1) : référentiels. Les noms normalisés (minuscules, sans accents) servent à l'unicité.
-- Les ingrédients et unités créés par les membres restent en PENDING jusqu'à validation (lot 7).

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL UNIQUE,
    slug        VARCHAR(80)  NOT NULL UNIQUE,
    description VARCHAR(300),
    illustration_key VARCHAR(255),
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    sort_order  INTEGER      NOT NULL DEFAULT 0
);

CREATE TABLE ingredients (
    id                 BIGSERIAL PRIMARY KEY,
    name               VARCHAR(120) NOT NULL,
    normalized_name    VARCHAR(120) NOT NULL UNIQUE,
    status             VARCHAR(20)  NOT NULL DEFAULT 'APPROVED',
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ingredients_status_check CHECK (status IN ('APPROVED', 'PENDING', 'REJECTED'))
);

CREATE TABLE units (
    id                 BIGSERIAL PRIMARY KEY,
    name               VARCHAR(60)  NOT NULL,
    normalized_name    VARCHAR(60)  NOT NULL UNIQUE,
    symbol             VARCHAR(20),
    status             VARCHAR(20)  NOT NULL DEFAULT 'APPROVED',
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT units_status_check CHECK (status IN ('APPROVED', 'PENDING', 'REJECTED'))
);

-- Seed initial (F23). Ajustable par migration ultérieure ou par l'administration (lot 7).
INSERT INTO categories (name, slug, description, sort_order) VALUES
    ('Entrées', 'entrees', 'Pour commencer le repas', 10),
    ('Plats', 'plats', 'Plats principaux', 20),
    ('Desserts', 'desserts', 'Pour finir en douceur', 30),
    ('Boissons', 'boissons', 'Jus, sirops et boissons chaudes ou froides', 40),
    ('Petit-déjeuner', 'petit-dejeuner', 'Pour bien commencer la journée', 50),
    ('Sauces', 'sauces', 'Sauces, vinaigrettes et condiments', 60);

INSERT INTO ingredients (name, normalized_name) VALUES
    ('Oeuf', 'oeuf'), ('Farine', 'farine'), ('Sucre', 'sucre'), ('Beurre', 'beurre'),
    ('Lait', 'lait'), ('Sel', 'sel'), ('Poivre', 'poivre'), ('Huile d''olive', 'huile d''olive'),
    ('Tomate', 'tomate'), ('Oignon', 'oignon'), ('Ail', 'ail'), ('Carotte', 'carotte'),
    ('Pomme de terre', 'pomme de terre'), ('Poulet', 'poulet'), ('Boeuf haché', 'boeuf hache'),
    ('Riz', 'riz'), ('Pâtes', 'pates'), ('Fromage râpé', 'fromage rape'),
    ('Crème fraîche', 'creme fraiche'), ('Citron', 'citron'), ('Persil', 'persil'),
    ('Chocolat noir', 'chocolat noir'), ('Levure chimique', 'levure chimique'),
    ('Vanille', 'vanille'), ('Miel', 'miel'), ('Pomme', 'pomme'),
    ('Champignon de Paris', 'champignon de paris');

INSERT INTO units (name, normalized_name, symbol) VALUES
    ('gramme', 'gramme', 'g'), ('kilogramme', 'kilogramme', 'kg'),
    ('millilitre', 'millilitre', 'ml'), ('centilitre', 'centilitre', 'cl'),
    ('litre', 'litre', 'l'), ('cuillère à café', 'cuillere a cafe', 'c. à café'),
    ('cuillère à soupe', 'cuillere a soupe', 'c. à soupe'), ('pincée', 'pincee', NULL),
    ('pièce', 'piece', 'pce');
