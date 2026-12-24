-- Lot 6 (PR 3) : commentaires sur les recettes publiques et signalements (F5).
-- Un commentaire n'est jamais supprimé physiquement : il passe à DELETED ou HIDDEN_BY_OWNER.

CREATE TABLE comments (
    id             BIGSERIAL PRIMARY KEY,
    public_id      UUID          NOT NULL UNIQUE,
    recipe_id      BIGINT        NOT NULL REFERENCES recipes (id) ON DELETE CASCADE,
    author_user_id BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content        VARCHAR(2000) NOT NULL,
    status         VARCHAR(20)   NOT NULL DEFAULT 'VISIBLE',
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT comments_status_check CHECK (status IN ('VISIBLE', 'HIDDEN_BY_OWNER', 'HIDDEN_BY_ADMIN', 'DELETED'))
);

CREATE INDEX idx_comments_recipe ON comments (recipe_id, created_at);

CREATE TABLE comment_reports (
    id               BIGSERIAL PRIMARY KEY,
    comment_id       BIGINT      NOT NULL REFERENCES comments (id) ON DELETE CASCADE,
    reporter_user_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason           VARCHAR(20) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT comment_reports_reason_check CHECK (reason IN ('SPAM', 'OFFENSIVE', 'OTHER')),
    CONSTRAINT uk_comment_reports_once UNIQUE (comment_id, reporter_user_id)
);
