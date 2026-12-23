ALTER TABLE tenants ADD COLUMN last_ticket_number INTEGER NOT NULL DEFAULT 1000;

CREATE TABLE tickets (
    id          UUID PRIMARY KEY,
    tenant_id   UUID         NOT NULL REFERENCES tenants (id),
    number      INTEGER      NOT NULL,
    subject     VARCHAR(200) NOT NULL,
    category_id UUID         NOT NULL REFERENCES categories (id),
    customer_id UUID         NOT NULL REFERENCES users (id),
    assignee_id UUID REFERENCES users (id),
    status      VARCHAR(20)  NOT NULL
        CHECK (status IN ('NEW', 'OPEN', 'IN_PROGRESS', 'WAITING_ON_CUSTOMER', 'RESOLVED', 'CLOSED')),
    priority    VARCHAR(10)  NOT NULL
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    UNIQUE (tenant_id, number)
);

CREATE INDEX tickets_customer_idx ON tickets (customer_id);
CREATE INDEX tickets_assignee_idx ON tickets (assignee_id);

CREATE TABLE messages (
    id          UUID PRIMARY KEY,
    -- Keeps the thread in order, even for messages saved at the same moment
    seq         BIGINT GENERATED ALWAYS AS IDENTITY,
    tenant_id   UUID        NOT NULL REFERENCES tenants (id),
    ticket_id   UUID        NOT NULL REFERENCES tickets (id),
    author_id   UUID        NOT NULL REFERENCES users (id),
    type        VARCHAR(10) NOT NULL CHECK (type IN ('PUBLIC', 'NOTE', 'EVENT')),
    body        TEXT,
    event_type  VARCHAR(30),
    event_value VARCHAR(100),
    created_at  TIMESTAMPTZ NOT NULL,
    CHECK ((type = 'EVENT') = (event_type IS NOT NULL)),
    CHECK ((type = 'EVENT') = (body IS NULL))
);

CREATE INDEX messages_ticket_idx ON messages (ticket_id, seq);

CREATE TABLE attachments (
    id         UUID PRIMARY KEY,
    tenant_id  UUID         NOT NULL REFERENCES tenants (id),
    message_id UUID         NOT NULL REFERENCES messages (id),
    file_name  VARCHAR(255) NOT NULL,
    size_bytes BIGINT       NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX attachments_message_idx ON attachments (message_id);
