CREATE TABLE categories (
    id               UUID PRIMARY KEY,
    tenant_id        UUID         NOT NULL REFERENCES tenants (id),
    name             VARCHAR(100) NOT NULL,
    default_priority VARCHAR(10)  NOT NULL
        CHECK (default_priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    created_at       TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX categories_tenant_name_key ON categories (tenant_id, lower(name));

-- The categories an agent handles. No rows means the agent handles all of them.
-- It has no tenant_id because it is only read through users, which has one.
CREATE TABLE agent_categories (
    user_id     UUID NOT NULL REFERENCES users (id),
    category_id UUID NOT NULL REFERENCES categories (id),
    PRIMARY KEY (user_id, category_id)
);
