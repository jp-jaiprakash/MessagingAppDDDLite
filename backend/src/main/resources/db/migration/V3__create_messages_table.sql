CREATE TABLE messages (
    id                  BIGSERIAL PRIMARY KEY,
    conversation_id     BIGINT NOT NULL REFERENCES conversations(id),
    sender_id           BIGINT NOT NULL REFERENCES users(id),
    content             TEXT NOT NULL,
    -- assigned atomically from conversations.last_seq at insert time -- never derived from
    -- client timestamp, clock skew and same-millisecond collisions make that unsafe (DESIGN.md 2.2)
    sequence_no         BIGINT NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'SENT',
    -- client-generated -- lets retries be idempotent instead of relying on a racy
    -- check-then-insert dedup (DESIGN.md 2.3)
    client_message_uuid UUID NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_messages_status CHECK (status IN ('SENT', 'DELIVERED')),
    CONSTRAINT uq_messages_conversation_seq UNIQUE (conversation_id, sequence_no),
    CONSTRAINT uq_messages_conversation_client_uuid UNIQUE (conversation_id, client_message_uuid)
);

CREATE INDEX idx_messages_conversation_seq ON messages (conversation_id, sequence_no);
