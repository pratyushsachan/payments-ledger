CREATE TABLE reconciliation_issues (
    id           UUID PRIMARY KEY,
    transfer_id  UUID,
    psp_ref      VARCHAR(64),
    kind         VARCHAR(32) NOT NULL,
    detail       VARCHAR(255),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);