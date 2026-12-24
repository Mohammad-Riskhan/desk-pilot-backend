-- One rating per ticket (FR-22)
CREATE TABLE ratings (
    id         UUID PRIMARY KEY,
    tenant_id  UUID        NOT NULL REFERENCES tenants (id),
    ticket_id  UUID        NOT NULL UNIQUE REFERENCES tickets (id),
    stars      INTEGER     NOT NULL CHECK (stars BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMPTZ NOT NULL
);

-- Entries are only ever added (FR-28)
CREATE TABLE audit_log (
    id           UUID PRIMARY KEY,
    tenant_id    UUID         NOT NULL REFERENCES tenants (id),
    -- Null when the system did it, for example an escalation
    actor_id     UUID REFERENCES users (id),
    action       VARCHAR(30)  NOT NULL,
    subject      VARCHAR(255) NOT NULL,
    before_value TEXT,
    after_value  TEXT,
    created_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX audit_log_tenant_idx ON audit_log (tenant_id, created_at DESC);
