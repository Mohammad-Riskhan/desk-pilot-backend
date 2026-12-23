CREATE TABLE tenants (
    id         UUID PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    code       VARCHAR(20)  NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    tenant_id     UUID         NOT NULL REFERENCES tenants (id),
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL
        CHECK (role IN ('CUSTOMER', 'AGENT', 'TEAM_LEADER', 'COMPANY_ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL,
    UNIQUE (tenant_id, email)
);
