-- Filled in by the AI triage. The suggestion is cleared when staff accept or ignore it.
ALTER TABLE tickets
    ADD COLUMN suggested_category_id UUID REFERENCES categories (id),
    ADD COLUMN suggested_priority    VARCHAR(10)
        CHECK (suggested_priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    ADD COLUMN unhappy               BOOLEAN NOT NULL DEFAULT FALSE;
