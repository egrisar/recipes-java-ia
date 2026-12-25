-- Lot 7 (PR 1) : journal d'audit des actions d'administration (S7.6).
-- Aucune donnée personnelle dans les détails : identifiants et codes d'action uniquement.

CREATE TABLE audit_logs (
    id            BIGSERIAL PRIMARY KEY,
    actor_user_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    action        VARCHAR(60)  NOT NULL,
    target_type   VARCHAR(40)  NOT NULL,
    target_id     VARCHAR(64)  NOT NULL,
    details       VARCHAR(500),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);
