-- Lot 2 (PR 2) : suppression différée, profil public, réinitialisation du mot de passe.

ALTER TABLE users ADD COLUMN deletion_scheduled_for TIMESTAMPTZ;

CREATE TABLE user_profiles (
    user_id    BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    pseudo     VARCHAR(30) NOT NULL,
    biography  VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Unicité du pseudo insensible à la casse.
CREATE UNIQUE INDEX uk_user_profiles_pseudo ON user_profiles (lower(pseudo));

CREATE TABLE password_reset_tokens (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id);
