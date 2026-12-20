-- Apply all statements in one transaction using psql -1 with ON_ERROR_STOP enabled.
ALTER TABLE user_accounts DROP CONSTRAINT IF EXISTS user_accounts_role_check;
UPDATE user_accounts SET role = 'EMPLOYEE' WHERE role = 'Employee';
ALTER TABLE user_accounts ADD CONSTRAINT user_accounts_role_check
    CHECK (role IN ('ADMIN', 'EMPLOYEE'));
