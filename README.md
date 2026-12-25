# TeamFlow

[![TeamFlow CI](https://github.com/Trulyapratim/TeamFlow/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Trulyapratim/TeamFlow/actions/workflows/ci.yml)
**Java 21 · Spring Boot 4 · React 19 · PostgreSQL 18**

TeamFlow helps team leads assign employees to projects without exceeding team limits. An administrator can review several assignments together and confirm them in one transaction. Employees sign in to see their own profile and projects.

**[Live demo](https://teamflow-demo-urmr.onrender.com/)** · [Run locally](#run-locally) · [Try an allocation](#try-an-allocation) · [Architecture](#architecture) · [API guide](#api-guide) · [Tests](#tests) · [Build history](#build-history)

The hosted demo requires sign-in and may take a moment to wake up after inactivity. To try the full admin workflow with your own account, [run TeamFlow locally](#run-locally).

![TeamFlow dashboard showing two active projects, one open place and the employees assigned to each team](docs/screenshots/dashboard.webp)

<details>
<summary>View the allocation and sign-in screens</summary>

**Employee allocation** · The assignment to teamFlow filled its last place. The project is now disabled for further selection, while Demo still has one opening.

![Allocation confirmation with one fully staffed project and one project still accepting employees](docs/screenshots/allocation.webp)

**Sign-in** · Administrators and employees use the same form. Their account determines which workspace opens.

![TeamFlow sign-in form with username or email and password fields](docs/screenshots/sign-in.webp)

</details>

## What happens when two admins want the last seat?

Imagine Priya needs to join **Atlas** and **Beacon**. Both have room when an admin reviews the draft. Before the admin clicks **Confirm assignments**, someone else fills the last seat on Beacon.

TeamFlow checks both projects again under database locks. The second check catches the conflict, so Priya joins **neither** project. The admin keeps the draft and can revise the plan. A successful review never reserves a seat.

```mermaid
flowchart TD
    A["Select one employee and several projects"] --> B["Save draft in the HTTP session"]
    B --> C{"Does the live review pass?"}
    C -->|No| D["Show blocking reasons"]
    D --> A
    C -->|Yes| E["Admin confirms"]
    E --> F["Lock projects in ascending ID order"]
    F --> G{"Still eligible for every project?"}
    G -->|No| H["Reject the batch and keep the draft"]
    H --> A
    G -->|Yes| I["Commit all memberships"]
    I --> J["Clear the draft"]
```

The [allocation service](src/main/java/com/teamflow/allocation/service/AllocationDraftService.java) enforces three rules for every selected project. Its status must be `PLANNED` or `ACTIVE`, the employee must be new to the team, and the current headcount must be below `maxTeamSize`.

## Run locally

Use Docker with Compose v2 and a Bash shell. The containers build the Java and React applications. The commands below use a fresh local database.

### 1. Get the code and set local credentials

```bash
git clone https://github.com/Trulyapratim/TeamFlow.git
cd TeamFlow
export TF_ADMIN_USERNAME=admin
read -rsp "Local database password: " TF_DB_PASSWORD && echo
read -rsp "Initial admin password: " TF_ADMIN_PASSWORD && echo
export TF_DB_PASSWORD TF_ADMIN_PASSWORD
```

Choose separate passwords. The admin password must be at least 12 characters and at most 72 UTF-8 bytes. Keep the database password for future starts. The prompts keep both values out of shell history.

### 2. Create the first administrator

```bash
docker compose -f compose.yml -f compose.bootstrap.yml up -d --build --wait
```

Wait for a successful start before continuing. The [bootstrap override](compose.bootstrap.yml) creates an administrator only when none exists. It cannot reset an existing password.

### 3. Restart without bootstrap credentials

```bash
docker compose down
unset TF_ADMIN_USERNAME TF_ADMIN_PASSWORD
docker compose up -d --wait
curl -fsS http://127.0.0.1:18080/actuator/health/readiness
```

Look for `"status":"UP"`. Open **[TeamFlow on port 18081](http://127.0.0.1:18081)** and sign in as `admin` with the password you chose. Port `18080` exposes Spring Boot directly for local diagnostics.

<details>
<summary>Stopping, restarting and troubleshooting</summary>

- Stop with `docker compose down`. The named PostgreSQL volume retains accounts and assignments. Adding `-v` deletes that data.
- In a new Bash session, return to the repository, set and export the original `TF_DB_PASSWORD`, then run `docker compose up -d --wait`. Skip the bootstrap override.
- If startup stalls, run `docker compose ps` and `docker compose logs --tail=80 db backend`. The backend waits for PostgreSQL, and the frontend waits for backend readiness.
- If a draft disappears after a restart or 30 minutes of inactivity, sign in and recreate it. Confirmed assignments live in PostgreSQL.

</details>

## Try an allocation

1. In **Employees**, create Priya with a unique email. Under **Accounts**, create her login with a temporary password. An employee record and a login are separate.
2. In **Projects**, create Atlas and Beacon. Give each a team limit of one and choose **Active** or **Planned**.
3. Open **Allocate employees**, select Priya and both projects, then click **Save and review**. Check the available capacity before choosing **Confirm assignments**.
4. In **Manage assignments**, inspect each team and Priya’s project list. Both projects should now show one member.
5. Sign out and log in using Priya’s email. Change the temporary password, sign in again and check that both projects appear in her workspace.

**Try the conflict case** on a fresh pair of projects. Pause after review in step 3. In a separate browser profile, sign in as an admin and assign a different employee to Beacon. Return to the first profile and confirm. Verify that Priya was never added to Atlas. Separate profiles keep the two session drafts independent.

## Architecture

TeamFlow runs as a single Spring Boot application with feature packages for employees, projects, allocation, directories and authentication. The local [Compose stack](compose.yml) runs the UI, API and database in separate containers.

```mermaid
flowchart TD
    B["Browser"] --> N["Nginx · localhost:18081"]
    N -->|Static files| R["React dashboard and employee workspace"]
    N -->|/api/| S["Spring Security"]
    S --> C["Spring MVC controllers"]
    C <-->|Draft| H["HTTP session"]
    C --> L["Transactional services"]
    L --> J["Spring Data JPA"]
    J --> P[("PostgreSQL")]
    F["Flyway at startup"] --> P
```

| Decision | Why it matters |
| --- | --- |
| [Session-backed drafts](src/main/java/com/teamflow/allocation/controller/AllocationDraftController.java) | A selection survives a page refresh. Saving a replacement draft changes only the current session. |
| [Ordered write locks](src/main/java/com/teamflow/project/repository/ProjectRepository.java) | Confirmations that overlap wait on the same project rows. Acquiring locks in a consistent order reduces deadlock risk. |
| One transaction per confirmation | The service validates every locked project before changing membership. A failed write rolls back the batch. The controller clears the draft only after the service returns successfully. |
| [Role-based access](src/main/java/com/teamflow/security/SecurityConfig.java) | Spring Security separates administrator operations from employee self-service. Employee lookups use the signed-in identity. Passwords are hashed with BCrypt. |
| [Versioned migrations](src/main/resources/db/migration/) | Flyway applies schema changes at startup. Hibernate validates the result. Readiness includes database connectivity. |

### Data model

Each row in `employee_project` assigns one employee to one project. The [Flyway baseline](src/main/resources/db/migration/B2__baseline_schema.sql) also allows an account to exist without an employee record. Only the fields relevant to allocation and sign-in are shown.

```mermaid
erDiagram
    employees ||--o{ employee_project : joins
    project ||--o{ employee_project : includes
    employees |o--o| user_accounts : links
    employees {
        bigint id PK
        varchar email UK
    }
    employee_project {
        bigint employee_id FK
        bigint project_id FK
    }
    project {
        bigint id PK
        varchar project_name
        integer max_team_size
        varchar status
    }
    user_accounts {
        bigint id PK
        bigint employee_id FK,UK
        varchar username UK
        varchar role
    }
```

**Why lock the project row?** A unique constraint on `(project_id, employee_id)` prevents duplicate membership. Two different employees can still compete for the same opening. Locking the project serializes those confirmations so the second request sees the updated headcount. The trade-off is that competing requests may wait for the first transaction to finish.

### Inside a confirmation

```mermaid
sequenceDiagram
    actor A as Admin
    participant C as Allocation controller
    participant S as Allocation service
    participant P as PostgreSQL
    A->>C: POST /api/admin/allocations/confirm
    C->>C: Load the session draft
    alt No draft
        C-->>A: 404 Not Found
    else Draft found
        C->>S: Confirm employee and project IDs
        S->>P: Lock projects in sorted order
        P-->>S: Current state and membership
        alt A project fails a business rule
            S-->>C: Allocation conflict
            C-->>A: 409 Conflict, draft retained
        else All checks and writes succeed
            S->>P: Persist memberships and commit
            S-->>C: Return assignment summary
            C->>C: Remove the draft
            C-->>A: 200 OK
        end
    end
```

## API guide

The React client uses a session cookie. For a custom client, keep cookies across requests, fetch `GET /api/auth/csrf` before writes and send the returned token using its `headerName`. Fetch a fresh token after signing in.

| Area | Requests |
| --- | --- |
| Session | `POST /api/auth/login` · `GET /api/auth/me` · `POST /api/auth/logout` |
| Employee workspace | `GET /api/employee/me` · `GET /api/employee/my-projects` |
| Admin directories | `GET /api/employees/search` · `GET /api/projects/search` |
| Account provisioning | `POST /api/admin/employees/{employeeId}/account` |
| Direct membership | `PUT` or `DELETE /api/projects/{projectId}/employees/{employeeId}` |
| Reports | `GET /api/projects/{id}/employees` · `GET /api/employees/{id}/projects` · `GET /api/admin/allocations` |

### Draft API

Send an authenticated `POST /api/admin/allocations/draft` with `Content-Type: application/json`. Replace the example IDs with existing records.

```json
{
  "employeeId": 7,
  "projectIds": [12, 19]
}
```

IDs must be positive. The project list must contain at least one ID and no duplicates. The server checks that the referenced records exist before storing the selection.

| Next request under `/api/admin/allocations` | Result |
| --- | --- |
| `GET /draft` | Restore the current selection. |
| `GET /draft/review` | Inspect `canConfirm` and `blockingReasons` against current data. |
| `POST /confirm` | Confirm the session draft without resending IDs. A business conflict returns `409`. |
| `DELETE /draft` | Discard the selection without changing existing memberships. |

## Tests

The most important tests exercise PostgreSQL directly through Testcontainers. They cover failures that are difficult to reproduce by clicking through the UI.

| Test | What it verifies |
| --- | --- |
| [Concurrent project updates](src/test/java/com/teamflow/project/integration/ProjectConcurrencyIntegrationTest.java) | Two assignments competing for capacity and a capacity edit racing an assignment both preserve the team limit. |
| [Batch confirmation](src/test/java/com/teamflow/allocation/integration/AllocationConfirmationIntegrationTest.java) | Two valid assignments persist together. A completed project or a forced database write failure leaves no partial batch. Concurrent confirmations respect capacity. |
| [Allocation security](src/test/java/com/teamflow/security/AllocationSecurityTest.java) | Employees cannot use the admin allocation endpoint. Administrators can reach it. |
| [Clean database startup](src/test/java/com/teamflow/migration/FlywayMigrationIntegrationTest.java) | Flyway initializes a fresh PostgreSQL database. |

To run the main [CI checks](.github/workflows/ci.yml) locally, use JDK 21, Node.js 24 and a running Docker engine.

```bash
# Backend, including PostgreSQL integration tests
DB_PASSWORD=ci-test-only ./mvnw -B test

# Frontend tests and production build
(cd frontend && npm ci && npm test && npm run build)

# Container builds
docker build -t teamflow-backend:ci .
docker build -t teamflow-frontend:ci ./frontend
```

## Build history

I built TeamFlow over November and December 2026. I started with employee and project records. The question that shaped the rest of the project was what an assignment should mean when the data changes between two clicks.

| Milestone | Engineering work |
| --- | --- |
| Nov 1–6 · [First employee API](https://github.com/Trulyapratim/TeamFlow/commit/4389f1074d71cda2f7d17fb68964f7e30050e978) | Connected PostgreSQL, added request validation and centralized API errors, then built employee CRUD. |
| Nov 7–10 · [Concurrent assignments](https://github.com/Trulyapratim/TeamFlow/commit/e3a7635d83109455e2d28731c2db19a22495e94a) | Protected the last available seat with a database lock and added a PostgreSQL concurrency test. |
| Nov 20–Dec 1 · [Batch allocation](https://github.com/Trulyapratim/TeamFlow/pull/1) | Added duplicate-ID and reference checks, session drafts, live review and atomic confirmation. |
| Dec 5–14 · [Access control](https://github.com/Trulyapratim/TeamFlow/pull/2) and [React UI](https://github.com/Trulyapratim/TeamFlow/pull/3) | Added database-backed accounts, employee self-service, paginated directories, reports and separate workspaces. |
| Dec 20 · [API integration](https://github.com/Trulyapratim/TeamFlow/pull/4), [CI](https://github.com/Trulyapratim/TeamFlow/pull/5) and [Flyway](https://github.com/Trulyapratim/TeamFlow/pull/6) | Connected the browser to Spring sessions, repaired employee login provisioning and made schema setup repeatable. |
| Dec 22–23 · [Containers](https://github.com/Trulyapratim/TeamFlow/pull/7), [readiness](https://github.com/Trulyapratim/TeamFlow/pull/8), [bootstrap](https://github.com/Trulyapratim/TeamFlow/pull/9), [production configuration](https://github.com/Trulyapratim/TeamFlow/pull/10) and [Render packaging](https://github.com/Trulyapratim/TeamFlow/pull/11) | Added health-gated startup, isolated first-run credentials and packaged the frontend and backend for deployment. |

The [December 23 CI run](https://github.com/Trulyapratim/TeamFlow/actions/runs/51412717571) passed on the [Render packaging commit](https://github.com/Trulyapratim/TeamFlow/commit/0df00a26def24af249713763d8fbb5ffe31fc8cb).

## Deployment options

- **Local development** uses [Compose](compose.yml) and [Nginx](frontend/nginx.conf) to serve React and proxy API requests under the same origin.
- **Production Compose** uses [separate configuration](compose.prod.yml) and the [production profile](src/main/resources/application-prod.properties). Terminate HTTPS at a trusted proxy so the browser sends secure session cookies.
- **Render** uses [a multi-stage Dockerfile](Dockerfile.render) to package the React build inside the Spring Boot JAR. The application runs as a non-root user and reads its port from `PORT` under the production profile.

For earlier design decisions and recorded test runs, see the [project notes](docs/project/README.md) and [test evidence](docs/project/evidence/README.md). These documents capture individual milestones. The current source and configuration reflect later changes.

---

Built by [Aman Prakash Sharma](https://github.com/Trulyapratim).
