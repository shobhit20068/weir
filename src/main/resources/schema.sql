CREATE TABLE IF NOT EXISTS call_log (
    id                 BIGSERIAL PRIMARY KEY,
    provider           VARCHAR(50)    NOT NULL,
    model              VARCHAR(150)   NOT NULL,
    prompt_tokens      INT            NOT NULL,
    completion_tokens  INT            NOT NULL,
    total_tokens       INT            NOT NULL,
    cost_usd           NUMERIC(12,6)  NOT NULL,
    latency_ms         BIGINT         NOT NULL,
    status             VARCHAR(20)    NOT NULL,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_call_log_created_at ON call_log (created_at);
CREATE INDEX IF NOT EXISTS idx_call_log_model ON call_log (model);
