ALTER TABLE user_accounts ADD COLUMN IF NOT EXISTS password_change_required boolean NOT NULL DEFAULT false;
ALTER TABLE user_accounts ADD COLUMN IF NOT EXISTS session_version bigint NOT NULL DEFAULT 0;
