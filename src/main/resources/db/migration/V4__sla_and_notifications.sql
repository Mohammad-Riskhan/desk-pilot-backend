ALTER TABLE users ADD COLUMN available BOOLEAN NOT NULL DEFAULT TRUE;

-- SLA targets: one row per company and priority
CREATE TABLE sla_targets (
    id                     UUID PRIMARY KEY,
    tenant_id              UUID        NOT NULL REFERENCES tenants (id),
    priority               VARCHAR(10) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    first_response_minutes INTEGER     NOT NULL CHECK (first_response_minutes > 0),
    resolution_minutes     INTEGER     NOT NULL CHECK (resolution_minutes >= first_response_minutes),
    UNIQUE (tenant_id, priority)
);

INSERT INTO sla_targets (id, tenant_id, priority, first_response_minutes, resolution_minutes)
SELECT gen_random_uuid(), tenants.id, defaults.priority, defaults.first_response, defaults.resolution
FROM tenants
CROSS JOIN (VALUES ('URGENT', 60, 240), ('HIGH', 240, 1440), ('MEDIUM', 480, 2880), ('LOW', 1440, 4320))
    AS defaults (priority, first_response, resolution);

-- SLA timers
ALTER TABLE tickets
    ADD COLUMN first_response_due_at TIMESTAMPTZ,
    ADD COLUMN resolution_due_at     TIMESTAMPTZ,
    ADD COLUMN first_responded_at    TIMESTAMPTZ,
    ADD COLUMN resolved_at           TIMESTAMPTZ,
    ADD COLUMN paused_at             TIMESTAMPTZ,
    ADD COLUMN paused_seconds        BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN sla_warned_at         TIMESTAMPTZ,
    ADD COLUMN escalated_at          TIMESTAMPTZ;

UPDATE tickets
SET first_response_due_at = tickets.created_at + make_interval(mins => target.first_response_minutes),
    resolution_due_at     = tickets.created_at + make_interval(mins => target.resolution_minutes),
    resolved_at           = CASE WHEN status IN ('RESOLVED', 'CLOSED') THEN updated_at END,
    paused_at             = CASE WHEN status IN ('WAITING_ON_CUSTOMER', 'RESOLVED') THEN updated_at END,
    first_responded_at    = (
        SELECT min(reply.created_at)
        FROM messages reply
        JOIN users author ON author.id = reply.author_id
        WHERE reply.ticket_id = tickets.id AND reply.type = 'PUBLIC' AND author.role <> 'CUSTOMER'
          -- The first message is the description, even when staff wrote it
          AND reply.seq > (SELECT min(seq) FROM messages WHERE ticket_id = tickets.id))
FROM sla_targets target
WHERE target.tenant_id = tickets.tenant_id AND target.priority = tickets.priority;

ALTER TABLE tickets
    ALTER COLUMN first_response_due_at SET NOT NULL,
    ALTER COLUMN resolution_due_at SET NOT NULL;

-- Events that nobody triggered, such as auto-assignment and escalation, have no author
ALTER TABLE messages ALTER COLUMN author_id DROP NOT NULL;
ALTER TABLE messages ADD CHECK (type = 'EVENT' OR author_id IS NOT NULL);

CREATE TABLE notifications (
    id         UUID PRIMARY KEY,
    tenant_id  UUID        NOT NULL REFERENCES tenants (id),
    user_id    UUID        NOT NULL REFERENCES users (id),
    ticket_id  UUID        NOT NULL REFERENCES tickets (id),
    type       VARCHAR(20) NOT NULL,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX notifications_user_idx ON notifications (user_id, created_at DESC);
