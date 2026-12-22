
# TeamFlow — One-Time Administrator Bootstrap

## Purpose

TeamFlow needs an initial administrator account when starting
with a fresh database.

Bootstrap credentials are used only during initial setup.
Normal application startup must not receive these credentials.

## Prerequisites

- Docker Desktop is running.
- The database is new and has no administrator.
- `.env.compose.local` contains the required bootstrap credentials.
- `.env.compose.local` is excluded from Git.

## 1. Start PostgreSQL

```bash
docker compose --env-file .env.compose.local up -d --wait db
```

## 2. Run the one-time administrator bootstrap

```bash
docker compose \
  --env-file .env.compose.local \
  -f compose.yml \
  -f compose.bootstrap.yml \
  run --rm --no-deps backend
```

Wait until Spring Boot finishes starting.

## 3. Verify administrator creation

Open a separate terminal:

```bash
docker compose --env-file .env.compose.local exec -T db \
  psql -U teamflow_lab -d teamflow_lab -Atqc \
  "SELECT COUNT(*) FROM user_accounts WHERE role = 'ADMIN';"
```

Expected result for a fresh database: `1`.

## 4. Stop the temporary backend

Return to the bootstrap terminal and press Ctrl+C.

The one-off backend container is removed automatically.

## 5. Start TeamFlow normally

```bash
docker compose --env-file .env.compose.local up -d backend frontend
```

Normal startup uses only `compose.yml`.

Verify the application and sign in with the administrator account.

## Security precautions

- Never commit `.env.compose.local` or actual credentials.
- Never include `compose.bootstrap.yml` in routine startup.
- Do not expose the bootstrap backend publicly.
- Never run `docker compose down -v` on a database whose data must be preserved.
- Rotate or retire bootstrap credentials after initial setup.
- Test this procedure against an isolated fresh database before production use.

After successful bootstrap, 
securely retire the bootstrap environment variables. Keep the administrator's login credentials 
in a password manager, and preserve the database password needed for normal operation.