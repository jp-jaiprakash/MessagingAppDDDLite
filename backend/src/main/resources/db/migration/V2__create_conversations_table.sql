-- user_a_id/user_b_id are always stored as (smaller id, larger id) by the application layer
-- before insert -- this canonical ordering plus the unique constraint below is what stops
-- two conversation rows existing for the same pair (e.g. one created as (1,2), another as (2,1))
CREATE TABLE conversations (
    id         BIGSERIAL PRIMARY KEY,
    user_a_id  BIGINT NOT NULL REFERENCES users(id),
    user_b_id  BIGINT NOT NULL REFERENCES users(id),
    -- atomic increment target: UPDATE conversations SET last_seq = last_seq + 1 WHERE id = ? RETURNING last_seq
    -- never read-then-write in app code -- see DESIGN.md 7.3
    last_seq   BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_conversations_pair UNIQUE (user_a_id, user_b_id),
    CONSTRAINT ck_conversations_canonical_order CHECK (user_a_id < user_b_id)
);
