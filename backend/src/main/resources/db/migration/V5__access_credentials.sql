CREATE TABLE credential_challenges(id uuid PRIMARY KEY,user_id uuid NOT NULL REFERENCES app_users ON DELETE CASCADE,
    purpose text NOT NULL CHECK(purpose IN ('CHANGE','RECOVERY')), digest text NOT NULL,
    credential_version bigint NOT NULL,email_key text,expires_at timestamptz NOT NULL,
    attempts int NOT NULL DEFAULT 0, consumed_at timestamptz);
CREATE UNIQUE INDEX ix_change_digest ON credential_challenges(digest) WHERE purpose='CHANGE';
CREATE INDEX ix_challenge_user ON credential_challenges(user_id);
CREATE INDEX ix_challenge_expiry ON credential_challenges(expires_at);
CREATE TABLE access_limits(bucket_key text PRIMARY KEY,window_end timestamptz NOT NULL,hits int NOT NULL);
