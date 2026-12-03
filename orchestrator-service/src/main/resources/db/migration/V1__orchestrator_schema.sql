CREATE TABLE workflow_executions (
    id VARCHAR(64) PRIMARY KEY,
    workflow_type VARCHAR(60) NOT NULL,
    idempotency_key VARCHAR(128) UNIQUE,
    user_id BIGINT,
    status VARCHAR(30) NOT NULL,
    current_step VARCHAR(80) NOT NULL,
    reference_id VARCHAR(64),
    result_payload VARCHAR(4000),
    error_message VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_workflow_user ON workflow_executions(user_id, created_at DESC);
