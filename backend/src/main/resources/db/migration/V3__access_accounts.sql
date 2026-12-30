ALTER TABLE app_users ADD COLUMN active boolean NOT NULL DEFAULT true,
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN credential_version bigint NOT NULL DEFAULT 0;
UPDATE app_users SET active=false WHERE deleted_at IS NOT NULL;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM app_users WHERE role_id IS NULL AND deleted_at IS NULL) THEN
        RAISE EXCEPTION 'Resolve accounts missing a role before migration';
    END IF;
END $$;
CREATE UNIQUE INDEX ux_users_username ON app_users(lower(trim(username)));
CREATE UNIQUE INDEX ux_users_email ON app_users(lower(trim(email)));
CREATE UNIQUE INDEX ux_roles_name ON app_roles(lower(trim(role_name)));
