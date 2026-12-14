# Backend milestones and API contracts

## M4.1 · v2.9 — Implement database user lookup and BCrypt

Account usernames map to Spring roles and enabled flags. Before upgrading an existing database with user_accounts, back it up and run src/main/resources/db/migration/V1__account_sessions.sql once using psql with ON_ERROR_STOP. This manual, idempotent baseline adds password-change and session-version defaults. Empty databases use the existing Hibernate schema setup.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 114, Failures: 0, Errors: 0, Skipped: 0

## M4.2 · v3.0 — Authenticate JSON requests using HTTP sessions

GET /api/auth/csrf returns token and headerName. Send that header with cookies on every write. POST /api/auth/login with username and password returns username, role, employeeId and passwordChangeRequired, also available at GET /api/auth/me. Refresh CSRF after login and POST /api/auth/logout (204). Sessions expire after 30 idle minutes. Use prod profile over HTTPS. Missing authentication returns 401, forbidden roles and invalid CSRF return 403.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 115, Failures: 0, Errors: 0, Skipped: 0
