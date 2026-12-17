-- Email verification and password reset tokens behave the same (single use, expiring, stored as a
-- SHA-256 hash), so they share one table with a purpose column.
ALTER TABLE email_verification_tokens RENAME TO one_time_tokens;
ALTER TABLE one_time_tokens RENAME CONSTRAINT email_verification_tokens_pkey TO one_time_tokens_pkey;
ALTER TABLE one_time_tokens RENAME CONSTRAINT email_verification_tokens_token_hash_key TO one_time_tokens_token_hash_key;
ALTER TABLE one_time_tokens RENAME CONSTRAINT email_verification_tokens_user_id_fkey TO one_time_tokens_user_id_fkey;

ALTER TABLE one_time_tokens ADD COLUMN purpose text NOT NULL DEFAULT 'EMAIL_VERIFICATION'
    CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET'));
ALTER TABLE one_time_tokens ALTER COLUMN purpose DROP DEFAULT;

DROP INDEX email_verification_tokens_user_idx;
CREATE INDEX one_time_tokens_user_purpose_idx ON one_time_tokens (user_id, purpose, created_at DESC);
