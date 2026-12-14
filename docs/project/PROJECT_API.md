# TeamFlow — Project API (local development baseline)

> **Current through M5.3 (v3.4).** See [verified backend contracts](BACKEND_MILESTONES.md). Older status and route proposals below are historical. Management uses /api/employees and /api/projects, allocation uses /api/admin/allocations, and self-service uses /api/employee. React integration remains M6.

**Documentation version:** 2.0  
**Last updated:** 2026-11-07  
**Status:** All five Project CRUD routes plus direct Employee assignment/removal routes are implemented. Direct assignment now preserves idempotency, rejects new assignments to `COMPLETED` or full projects, and returns HTTP 409 for business conflicts. Project updates reject `maxTeamSize` values below the current team size. Transactional assignment/update/removal use a pessimistic Project-row lookup. The owner reported 17 Project service tests, 13 Project controller tests, and a full Maven suite of 47 passed with 0 failures, 0 errors, and 0 skipped. Actual PostgreSQL lock serialization remains unverified pending an integration test.

> **Verification update (2026-11-20, v2.3):** Owner-supplied terminal output confirms 20/20 PostgreSQL concurrency test executions and 67/67 clean Maven executions passed (0 failures, 0 errors, 0 skipped). See `evidence/postgresql-concurrency-full-suite-2026-11-20.md`. Earlier test-pending notes below are historical snapshots. The session-based bulk allocation workflow is still only designed, not implemented. Tested working-tree Git SHA is unknown.

> These are local development routes under `/api/projects`. They are not yet protected by Spring Security. Do not expose them publicly before the agreed administrator authorization and route policy are implemented.

## Base URL and startup

```text
http://localhost:8080
```

Start the backend from the repository root. In a new macOS terminal, load the local database environment first:

```bash
source .env.local
./mvnw spring-boot:run
```

Keep the application process running and use another terminal for `curl` requests. Never put the actual database password in this document or source control.

## Endpoints

| Method | Route | Success response | Other behavior |
|---|---|---|---|
| `POST` | `/api/projects` | `201 Created` + `ProjectResponse` | Invalid DTO values are expected to return 400 through Bean Validation; API validation test is a follow-up |
| `GET` | `/api/projects` | `200 OK` + array of `ProjectResponse` | Returns `[]` when no projects exist |
| `GET` | `/api/projects/{id}` | `200 OK` + `ProjectResponse` | `404 Not Found` when absent |
| `PUT` | `/api/projects/{id}` | `200 OK` + updated `ProjectResponse` | `404 Not Found` when absent; `409 Conflict` if requested `maxTeamSize` is below the current assigned team size |
| `DELETE` | `/api/projects/{id}` | `204 No Content` | `404 Not Found` when absent |
| `PUT` | `/api/projects/{projectId}/employees/{employeeId}` | `204 No Content` | `404 Not Found` if the project or employee is absent; no request body |
| `DELETE` | `/api/projects/{projectId}/employees/{employeeId}` | `204 No Content` | `404 Not Found` if the project or employee is absent; no request body |

## Employee–Project assignment endpoints

The Project API exposes direct association management at the local-development baseline. These operations modify the join-table relationship; they do not create, update, or delete either parent record.

| Method | Route | Service behavior | Success / missing-resource behavior |
|---|---|---|---|
| `PUT` | `/api/projects/{projectId}/employees/{employeeId}` | Idempotently assigns a new employee after checking project status and capacity | `204 No Content`; `404 Not Found` if either record does not exist; `409 Conflict` if a new assignment targets a `COMPLETED` or full project |
| `DELETE` | `/api/projects/{projectId}/employees/{employeeId}` | Removes the association if present | `204 No Content`; `404 Not Found` if either record does not exist |

No JSON request body is required. At service level, repeated assignment is idempotent and does not add a duplicate association; this existing pair check runs before status/capacity checks, so retrying an already-completed assignment remains a successful no-op. A new assignment is rejected when the Project status is `COMPLETED` or when `currentTeamSize >= maxTeamSize`; `AllocationConflictException` is mapped to HTTP `409 Conflict`. Repeated removal is a no-op when both parent records exist and the link is already absent. The controller returns 404 when the service reports that a project or employee cannot be found.

Project updates also reject a requested `maxTeamSize` lower than the current assigned employee count; a value equal to the current count is allowed. The assignment, Project update, and association-removal service paths use `findByIdForUpdate()` backed by a JPA `PESSIMISTIC_WRITE` lock and execute within transactional service methods. This is the intended serialization strategy for a single Project row. Current Mockito tests verify service behavior and repository method usage; PostgreSQL-backed concurrent transaction testing is still required to prove actual lock behavior.

Example requests (use IDs returned by the current API/database; the IDs below are from the manual verification session):

```bash
# Assign Employee 5 to Project 2
curl -i -X PUT http://localhost:8080/api/projects/2/employees/5

# Remove the association
curl -i -X DELETE http://localhost:8080/api/projects/2/employees/5
```

Both requests were manually observed to return `204 No Content` in Postman. These routes are not yet protected by Spring Security and are for local development only.

## Request and response fields

`ProjectCreateRequest` and `ProjectUpdateRequest` are Java records. The implementation shared during the build session has these fields:

| Field | Java type | Request rule |
|---|---|---|
| `projectName` | `String` | Required; `@NotBlank` |
| `clientName` | `String` | Optional / nullable |
| `startDate` | `LocalDate` | Required; `@NotNull`; JSON uses ISO date `YYYY-MM-DD` |
| `budget` | `BigDecimal` | Required; `@NotNull`; minimum `0.00`; up to 12 integer digits and 2 fraction digits |
| `maxTeamSize` | `Integer` | Required; `@NotNull` and `@Positive` |
| `status` | `ProjectStatus` | Required; one of `PLANNED`, `ACTIVE`, `COMPLETED` |

`ProjectResponse` returns `projectId`, `projectName`, `clientName`, `startDate`, `budget`, `maxTeamSize`, and `status`. The response field `projectId` is mapped from the entity's generated `id`.

The entity is mapped to the singular PostgreSQL table name `project`. Its `status` enum is persisted as text using `EnumType.STRING`. The configured local Hibernate `ddl-auto=update` is a development convenience; a migration tool must be selected before production schema management.

## cURL examples

### Create

```bash
curl -i -X POST http://localhost:8080/api/projects \
  -H "Content-Type: application/json" \
  -d '{
    "projectName": "TeamFlow Internal Platform",
    "clientName": "TeamFlow",
    "startDate": "2026-11-10",
    "budget": 250000.00,
    "maxTeamSize": 8,
    "status": "PLANNED"
  }'
```

The automated `ProjectControllerTest` asserts HTTP 201 and the JSON response fields. During manual testing, the project created by the create flow appeared in `GET /api/projects` as ID 1. The separate manual POST response was not retained in the conversation, so this document does not claim to have captured that terminal response.

### List all

```bash
curl -i http://localhost:8080/api/projects
```

### Find by ID

```bash
curl -i http://localhost:8080/api/projects/1
```

### Update by ID (full replacement-style request)

```bash
curl -i -X PUT http://localhost:8080/api/projects/1 \
  -H "Content-Type: application/json" \
  -d '{
    "projectName": "TeamFlow Enterprise Platform",
    "clientName": "TeamFlow",
    "startDate": "2026-11-10",
    "budget": 300000.00,
    "maxTeamSize": 10,
    "status": "PLANNED"
  }'
```

### Delete by ID

```bash
curl -i -X DELETE http://localhost:8080/api/projects/1
```

A successful delete returns `204 No Content`; fetching the same ID afterward should return `404 Not Found`.

## Manual verification log — 2026-11-07

| Check | Observed result | Status |
|---|---|---|
| Initial list before creating a project | `GET /api/projects` returned HTTP 200 and `[]` | Verified |
| Project created through POST flow | Follow-up `GET /api/projects` returned ID 1 with project name `TeamFlow Internal Platform`, client `TeamFlow`, start date `2026-11-10`, budget `250000.00`, max team size `8`, status `PLANNED` | Persistence verified by list; separate POST response not retained |
| Find ID 1 | `GET /api/projects/1` returned HTTP 200 | Verified |
| Update ID 1 | PUT returned HTTP 200 with name `TeamFlow Enterprise Platform`, budget `300000.00`, max team size `10`, status `PLANNED` | Verified |
| Verify update persistence | Subsequent GET ID 1 returned the updated fields | Verified |
| Delete ID 1 | DELETE returned HTTP 204 with no body | Verified |
| Fetch deleted ID 1 | Subsequent GET ID 1 returned HTTP 404 | Verified |
| List after deletion | `GET /api/projects` returned HTTP 200 and `[]` | Verified |

### Employee–Project relationship verification — 2026-11-07

| Check | Observed result | Status |
|---|---|---|
| Assign Employee ID 5 to Project ID 2 | `PUT /api/projects/2/employees/5` returned HTTP 204 | Verified in Postman |
| Inspect join row after assignment | DBeaver query joining `employee_project`, `project`, and `employees` returned one row: Project 2 (`TeamFlow Association Test`) ↔ Employee 5 (`Aman Test`) | Verified in PostgreSQL |
| Remove Employee 5 from Project 2 | `DELETE /api/projects/2/employees/5` returned HTTP 204 | Verified in Postman |
| Inspect join row after removal | Re-running the same filtered join query returned zero rows | Verified in PostgreSQL |
| Check Employee ID 5 after removal | `SELECT id, name, email FROM employees WHERE id = 5` returned one row: `5`, `Aman Test`, `aman.unique.20261106@example.com` | Verified in DBeaver (screenshot evidence) |
| Check Project ID 2 after removal | `SELECT id, project_name FROM project WHERE id = 2` returned one row: `2`, `TeamFlow Association Test` | Verified in DBeaver (screenshot evidence) |
| Check filtered association after removal | `SELECT * FROM employee_project WHERE project_id = 2 AND employee_id = 5` returned zero rows | Verified in DBeaver (screenshot evidence) |

The two parent-record checks above were run separately after unassignment. Their screenshots are `evidence/dbeaver-project-remains-after-unassignment.png` and `evidence/dbeaver-employee-remains-after-unassignment.png`. Together with the zero-row join-table result, they confirm that unassignment preserves both parent records.

The query used to inspect the association was:

```sql
SELECT
    ep.project_id,
    p.project_name,
    ep.employee_id,
    e.name AS employee_name
FROM employee_project ep
JOIN project p ON p.id = ep.project_id
JOIN employees e ON e.id = ep.employee_id
WHERE ep.project_id = 2
  AND ep.employee_id = 5;
```

Before removal it returned one row; after removal it returned no rows. This establishes that the join-table record was inserted and then removed.

### Parent deletion with an existing assignment — Project direction — 2026-11-07

A disposable Project and Employee were created for this check:

| Record | ID | Name |
|---|---:|---|
| Project | 4 | `TF Delete Project Check 20261107` |
| Employee | 9 | `TF Delete Employee Check` |

| Check | Observed result | Status |
|---|---|---|
| Assign Employee 9 to Project 4 | `PUT /api/projects/4/employees/9` returned HTTP 204; a DBeaver join query showed the pair | Verified |
| Project row after delete operation | `SELECT * FROM project WHERE id = 4` returned zero rows | Verified in PostgreSQL |
| Employee row after Project deletion | `SELECT * FROM employees WHERE id = 9` returned one row (`TF Delete Employee Check`) | Verified in PostgreSQL |
| Association after Project deletion | `SELECT * FROM employee_project WHERE project_id = 4 AND employee_id = 9` returned zero rows | Verified in PostgreSQL |
| Fetch deleted Project | `GET /api/projects/4` returned HTTP 404 | Verified in Postman |
| DELETE response status | No screenshot/response body for the DELETE request was supplied; do not record a specific status code from this evidence set | Not captured |

The supplied screenshots are stored as `evidence/dbeaver-project-absent-after-delete.png`, `evidence/dbeaver-employee-remains-after-project-delete.png`, `evidence/dbeaver-association-removed-after-project-delete.png`, and `evidence/postman-get-deleted-project-404.png`. This verifies the Project-deletion direction only. The inverse scenario—deleting an Employee while it is assigned to Project 5—has now also been manually verified: Employee 9 was removed, Project 5 remained, and the matching join row was absent. See the Employee-direction lifecycle section below.

## Automated verification log — 2026-11-07

The project owner reported the following focused and full-suite results after the M3.1 direct-assignment safeguards and Project-row lock lookup were added:

| Test class | Scope | Result |
|---|---|---:|
| `ProjectServiceTest` | Project CRUD, assignment/removal relationship behavior, completed/full-project rejection, capacity-reduction rejection and equal-capacity boundary behavior. Uses mocked repositories. | 17 passed |
| `ProjectControllerTest` | Project CRUD and relationship endpoints, including the business-conflict HTTP response. Uses a mocked `ProjectService`. | 13 passed |
| **Full Maven suite** | All currently discovered tests, including Employee tests and the Spring application-context test. | **47 passed, 0 failures, 0 errors, 0 skipped** |

Full-suite command reported by the owner:

```bash
source .env.local && ./mvnw test
```

**Coverage boundary:** The service tests mock the repository and the MVC tests mock the service. They do not execute a real PostgreSQL `SELECT ... FOR UPDATE` under competing transactions. A PostgreSQL-backed integration/concurrency test is still required. The reported 47-test suite does not yet include proof that two simultaneous assignments cannot both consume the final seat.

## Known limitations and follow-ups

- The service tests mock the repository; the MVC tests mock the service. They do not replace repository/database integration tests.
- Add automated Project request-validation tests (invalid project name, negative budget, invalid team size, and missing required fields).
- Consider API error-body assertions as well as status-only assertions for not-found/validation cases.
- The Project delete service still uses its existing check-then-delete path. The relationship mapping has no `CascadeType.REMOVE`, and both deletion directions have now been manually verified for join-row cleanup and preservation of the opposite parent. Add PostgreSQL-backed automated integration tests to protect these behaviors. The successful unassignment test is separate: it confirms both parent rows remain after the association itself is removed.
- Project routes are not yet protected by Spring Security and should remain local-development APIs until authorization is implemented.
- `ddl-auto=update` is not a production migration strategy; choose and configure Flyway or Liquibase before production.
- The higher-level session-backed allocation draft/review/confirmation workflow and multi-project atomicity are not implemented. Completed-project rejection, `maxTeamSize` enforcement, and a pessimistic Project-row lookup are implemented for the existing direct single-project paths; PostgreSQL-backed concurrency verification remains pending.

## Important implementation notes

- `ProjectService` maps request DTOs to `Project` entities and maps persisted entities to `ProjectResponse`; controllers do not return the JPA entity directly.
- `ProjectService` provides Project CRUD plus transactional assignment/removal operations. Assignment, Project update, and removal use the `findByIdForUpdate` repository method; the service checks idempotency, completed-project status, and team capacity before creating a new association. Project update prevents capacity from dropping below the current team size.
- `ProjectStatus` is persisted as a string enum; do not change enum names without a migration/data-compatibility review once real data depends on them.
- The Project entity owns the many-to-many mapping; Employee is the inverse side. Do not add `CascadeType.REMOVE` across this association. The service helpers update both collections; the database join-table row was manually verified before and after removal.


### Parent deletion with an existing assignment — Employee direction — 2026-11-07

This reverse-direction check used Employee ID 9 and disposable Project ID 5 (`TF Employee Delete Check 20261107`).

| Check | Observed result | Status |
|---|---|---|
| Assign Employee 9 to Project 5 | `PUT /api/projects/5/employees/9` returned HTTP 204; DBeaver showed one joined row | Verified |
| Delete Employee 9 | First attempt returned 409 and made no partial database change; after the local implementation was adjusted, retry returned HTTP 204 | Verified in Postman |
| Employee row | `SELECT * FROM employees WHERE id = 9` returned zero rows | Verified in PostgreSQL |
| Project row | `SELECT * FROM project WHERE id = 5` returned one row | Verified in PostgreSQL |
| Association row | `SELECT * FROM employee_project WHERE project_id = 5 AND employee_id = 9` returned zero rows | Verified in PostgreSQL |
| Follow-up GET for deleted Employee | Not captured in this scenario | Not verified |

The reverse direction is manually verified for Employee deletion, join-row cleanup, and Project preservation. The final Java source diff was not included in the evidence checkpoint. Both deletion directions now have manual local database evidence; automated PostgreSQL-backed integration tests remain open. See the matching screenshots in `evidence/README.md`.
