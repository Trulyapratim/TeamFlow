# Backend milestones and API contracts

## M4.1 · v2.9 — Implement database user lookup and BCrypt

Account usernames map to Spring roles and enabled flags. Before upgrading an existing database with user_accounts, back it up and run src/main/resources/db/migration/V1__account_sessions.sql once using psql with ON_ERROR_STOP. This manual, idempotent baseline adds password-change and session-version defaults. Empty databases use the existing Hibernate schema setup.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 114, Failures: 0, Errors: 0, Skipped: 0
