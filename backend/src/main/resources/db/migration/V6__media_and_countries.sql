-- Lot 3 (PR 3) : photos (recette, profil) et pays du profil.

CREATE TABLE countries (
    id     BIGSERIAL PRIMARY KEY,
    code   CHAR(2)      NOT NULL UNIQUE,
    name   VARCHAR(100) NOT NULL,
    active BOOLEAN      NOT NULL DEFAULT TRUE
);

INSERT INTO countries (code, name) VALUES
    ('FR', 'France'), ('BE', 'Belgique'), ('CH', 'Suisse'), ('LU', 'Luxembourg'),
    ('MC', 'Monaco'), ('CA', 'Canada'), ('DE', 'Allemagne'), ('ES', 'Espagne'),
    ('IT', 'Italie'), ('PT', 'Portugal'), ('GB', 'Royaume-Uni'), ('US', 'États-Unis'),
    ('MA', 'Maroc'), ('DZ', 'Algérie'), ('TN', 'Tunisie'), ('SN', 'Sénégal'),
    ('CI', 'Côte d''Ivoire'), ('CM', 'Cameroun'), ('RE', 'La Réunion'), ('GP', 'Guadeloupe'),
    ('MQ', 'Martinique');

ALTER TABLE user_profiles ADD COLUMN country_id BIGINT REFERENCES countries (id);
ALTER TABLE user_profiles ADD COLUMN photo_key VARCHAR(255);
