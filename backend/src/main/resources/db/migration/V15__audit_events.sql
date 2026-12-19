-- Purpose: Create append-only audit_event table and immutability trigger.
-- Tables affected: audit_event.
-- Date: 2026-12-19

CREATE TABLE audit_event (
    id UUID PRIMARY KEY,
    repair_request_id UUID,
    actor_user_id UUID NOT NULL,
    actor_role VARCHAR(32) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    from_status VARCHAR(64),
    to_status VARCHAR(64),
    details_json TEXT,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_event_request_created_at
    ON audit_event(repair_request_id, created_at ASC);

CREATE INDEX idx_audit_event_actor_created_at
    ON audit_event(actor_user_id, created_at DESC);

-- Evidence must not be editable: reject any UPDATE or DELETE on audit_event at the database level
-- so even direct SQL or buggy application code cannot alter historical audit records.
CREATE OR REPLACE FUNCTION prevent_audit_event_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_event is append-only; % is not allowed', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_event_immutable
    BEFORE UPDATE OR DELETE ON audit_event
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_event_mutation();
