CREATE TABLE buildings(id uuid PRIMARY KEY, name text NOT NULL, zone text NOT NULL);
CREATE TABLE tenants(id uuid PRIMARY KEY, building_id uuid NOT NULL REFERENCES buildings,
    name text NOT NULL, contact_email text NOT NULL, active boolean NOT NULL DEFAULT true,
    UNIQUE(id,building_id));
CREATE TABLE contracts(id uuid PRIMARY KEY, building_id uuid NOT NULL REFERENCES buildings,
    tenant_id uuid NOT NULL, number text NOT NULL, valid_from date NOT NULL, valid_to date,
    active boolean NOT NULL DEFAULT true, CHECK(valid_to > valid_from),
    FOREIGN KEY(tenant_id,building_id) REFERENCES tenants(id,building_id), UNIQUE(building_id,number));
CREATE TABLE account_grants(user_id uuid REFERENCES app_users, building_id uuid REFERENCES buildings,
    role text CHECK(role IN ('MANAGER','RECEPTION')), PRIMARY KEY(user_id,building_id,role));
CREATE TABLE contract_members(id uuid PRIMARY KEY, contract_id uuid NOT NULL REFERENCES contracts,
    user_id uuid NOT NULL REFERENCES app_users, UNIQUE(contract_id,user_id));
CREATE INDEX ix_members_user ON contract_members(user_id);
ALTER TABLE buildings ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(), ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN created_by text NOT NULL DEFAULT 'system', ADD COLUMN updated_by text NOT NULL DEFAULT 'system';
ALTER TABLE tenants ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(), ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN created_by text NOT NULL DEFAULT 'system', ADD COLUMN updated_by text NOT NULL DEFAULT 'system';
ALTER TABLE contracts ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(), ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN created_by text NOT NULL DEFAULT 'system', ADD COLUMN updated_by text NOT NULL DEFAULT 'system';
ALTER TABLE contract_members ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(), ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN created_by text NOT NULL DEFAULT 'system', ADD COLUMN updated_by text NOT NULL DEFAULT 'system';
