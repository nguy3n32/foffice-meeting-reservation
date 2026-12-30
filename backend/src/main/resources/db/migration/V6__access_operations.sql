CREATE TABLE access_commands(scope text, key uuid, fingerprint text NOT NULL,http_status int,
    result_json text, expires_at timestamptz NOT NULL,PRIMARY KEY(scope,key));
CREATE INDEX ix_commands_expiry ON access_commands(expires_at);
CREATE TABLE access_audit(id uuid PRIMARY KEY, actor_id uuid,target_id uuid,building_id uuid,
    action text NOT NULL, request_id uuid NOT NULL,outcome text NOT NULL,at timestamptz NOT NULL,
    changes text);
CREATE TABLE credential_mail(id uuid PRIMARY KEY,user_id uuid NOT NULL REFERENCES app_users ON DELETE CASCADE,
    member_id uuid REFERENCES contract_members, challenge_id uuid REFERENCES credential_challenges ON DELETE CASCADE,
    credential_version bigint NOT NULL,kind text NOT NULL,ciphertext text,key_id text NOT NULL,
    status text NOT NULL,attempts int NOT NULL DEFAULT 0,next_at timestamptz NOT NULL,lease_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT now());
CREATE INDEX ix_mail_queue ON credential_mail(status,next_at);
CREATE INDEX ix_mail_member ON credential_mail(member_id,created_at);
