-- After V005. Keep existing users and credentials; application restart required.
-- A version in the session must match the database on every protected request.
-- Run 01_preflight first; case-insensitive duplicates must be resolved by the team.
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_ci ON users(lower(btrim(email)));
ALTER TABLE users ADD COLUMN IF NOT EXISTS auth_version BIGINT NOT NULL DEFAULT 1 CHECK (auth_version >= 1);

CREATE OR REPLACE FUNCTION bump_user_auth_version() RETURNS trigger
LANGUAGE plpgsql AS $body$
BEGIN
    IF NEW.password_hash IS DISTINCT FROM OLD.password_hash
        OR NEW.is_active IS DISTINCT FROM OLD.is_active THEN
        NEW.auth_version := OLD.auth_version + 1;
    END IF;
    RETURN NEW;
END;
$body$;
DROP TRIGGER IF EXISTS trg_user_auth_version ON users;
CREATE TRIGGER trg_user_auth_version BEFORE UPDATE OF password_hash,is_active ON users
FOR EACH ROW EXECUTE FUNCTION bump_user_auth_version();

CREATE OR REPLACE FUNCTION bump_staff_auth_version() RETURNS trigger
LANGUAGE plpgsql AS $body$
BEGIN
    IF NEW.role IS DISTINCT FROM OLD.role THEN
        UPDATE users SET auth_version=auth_version+1 WHERE id=NEW.user_id;
    END IF;
    RETURN NEW;
END;
$body$;
DROP TRIGGER IF EXISTS trg_staff_auth_version ON staff;
CREATE TRIGGER trg_staff_auth_version AFTER UPDATE OF role ON staff
FOR EACH ROW EXECUTE FUNCTION bump_staff_auth_version();
