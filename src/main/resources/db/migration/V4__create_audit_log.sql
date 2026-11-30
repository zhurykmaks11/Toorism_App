-- Лаба №10: журнал аудиту — кожен запит до API зберігається в базі
CREATE TABLE audit_log (
    id          BIGSERIAL PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL,
    method      VARCHAR(10)  NOT NULL,
    path        VARCHAR(500) NOT NULL,
    status      INTEGER      NOT NULL,
    auth_type   VARCHAR(10)  NOT NULL,
    duration_ms BIGINT       NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_username ON audit_log (username);
CREATE INDEX idx_audit_log_created_at ON audit_log (created_at);
