ALTER TABLE conversations
    ADD COLUMN user_a_last_read_seq BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN user_b_last_read_seq BIGINT NOT NULL DEFAULT 0;
