DROP VIEW IF EXISTS role_permission;
DROP VIEW IF EXISTS user_permission;

DROP INDEX IF EXISTS idx_app_users_role_id;

DROP TABLE IF EXISTS permissions;
DROP TABLE IF EXISTS app_users;
DROP TABLE IF EXISTS app_roles;

CREATE TABLE IF NOT EXISTS app_roles (
    id UUID PRIMARY KEY,
    role_name VARCHAR(255),
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    updated_by VARCHAR(255) NOT NULL
);


CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    username VARCHAR(50) UNIQUE,
    password VARCHAR(255),
    email VARCHAR(100) UNIQUE,
    full_name VARCHAR(100),
    deleted_at TIMESTAMP,
    change_password BOOLEAN NOT NULL,
    role_id UUID REFERENCES app_roles(id),
    created_at TIMESTAMP NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    updated_by VARCHAR(255) NOT NULL
);

CREATE INDEX idx_app_users_role_id ON app_users(role_id);

CREATE TABLE permissions (
    id UUID PRIMARY KEY,
    role_id UUID REFERENCES app_roles(id),
    user_id UUID REFERENCES app_users(id),
    entity_type VARCHAR(255) NOT NULL,
    can_view BOOLEAN NOT NULL DEFAULT FALSE,
    can_create BOOLEAN NOT NULL DEFAULT FALSE,
    can_edit BOOLEAN NOT NULL DEFAULT FALSE,
    can_delete BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    updated_by VARCHAR(255) NOT NULL,
    CONSTRAINT permissions_one_owner CHECK ((role_id IS NULL) <> (user_id IS NULL)),
    UNIQUE (role_id, entity_type),
    UNIQUE (user_id, entity_type)
);

CREATE VIEW role_permission AS
SELECT role_id as roleId, entity_type as entityType, can_view as canView,
       can_create as canCreate, can_edit as canEdit, can_delete as canDelete
FROM permissions
WHERE role_id IS NOT NULL
WITH CHECK OPTION;

CREATE VIEW user_permission AS
SELECT user_id as userId, entity_type as entityType, can_view as canView,
       can_create as canCreate, can_edit as canEdit, can_delete as canDelete
FROM permissions
WHERE user_id IS NOT NULL
WITH CHECK OPTION;
