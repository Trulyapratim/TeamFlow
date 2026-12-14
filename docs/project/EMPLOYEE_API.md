# TeamFlow — Employee API (local development baseline)

> **Current through M5.3 (v3.4).** See [verified backend contracts](BACKEND_MILESTONES.md). Older status and route proposals below are historical. Management uses /api/employees and /api/projects, allocation uses /api/admin/allocations, and self-service uses /api/employee. React integration remains M6.

**Documentation version:** 1.4  
**Last updated:** 2026-11-07  
**Status:** All five CRUD endpoints and the listed Employee create-request edge cases have been manually verified. Initial automated coverage is also in place: 8 Employee service tests and 8 Employee MVC/controller tests pass; the latest full Maven suite reports 42 passed, 0 failures, 0 errors, and 0 skipped (including the Project and relationship suites). See the automated verification section for exact scope and remaining gaps.

> These routes are currently local development endpoints. They are not yet protected by Spring Security. The intended production/admin route prefix is `/api/admin/employees`; do not expose these current routes publicly before authentication and authorization are implemented.

## Base URL

```text
http://localhost:8080
```

Start the backend from the project root. In a new terminal session, load the local environment variables first:

```bash
source .env.local
./mvnw spring-boot:run
```

Keep the application terminal running and use another terminal for `curl` commands.

## Endpoints

| Method | Route | Success response | Other behavior |
|---|---|---|---|
| `POST` | `/api/employees` | `201 Created` + employee JSON | Invalid field values, empty body, and malformed JSON return 400; duplicate email returns 409 Conflict |
| `GET` | `/api/employees` | `200 OK` + JSON array | Empty array if no employees |
| `GET` | `/api/employees/{id}` | `200 OK` + employee JSON | `404 Not Found` when absent |
| `PUT` | `/api/employees/{id}` | `200 OK` + updated employee JSON | `404 Not Found` when absent |
| `DELETE` | `/api/employees/{id}` | `204 No Content` | `404 Not Found` when absent |

## Request DTO

Both create and update request records currently contain the complete employee fields. The `EmployeeUpdateRequest` annotations were reviewed from the submitted source; verify `EmployeeCreateRequest` directly in the repository before assuming its exact annotation set is identical:

```json
{
  "name": "Neha Verma",
  "email": "neha.teamflow.2026@example.com",
  "designation": "Backend Developer",
  "salary": 45000
}
```

Current validation constraints:

| Field | Constraints |
|---|---|
| `name` | `@NotBlank` |
| `email` | `@NotBlank`, `@Email` (confirmed for update DTO; verify create DTO source) |
| `designation` | `@NotBlank` (confirmed for update DTO; verify create DTO source) |
| `salary` | `@NotNull`, `@DecimalMin("0.0")`, `@Digits(integer = 10, fraction = 2)` (confirmed for update DTO; verify create DTO source) |

For `EmployeeCreateRequest`, confirm the latest annotations in the actual source before relying on exact validation behavior. The previous review identified that email should have both `@NotBlank` and `@Email`, and salary should also have `@Digits` to align with `NUMERIC(12,2)`; those refinements were recommended, but the complete latest create DTO was not shared for final verification.

The API response uses `EmployeeResponse`, not the JPA entity:

```json
{
  "id": 1,
  "name": "Rahul",
  "email": "rahul@gmail.com",
  "designation": "Developer",
  "salary": 45000.00
}
```

## cURL examples

### Create

```bash
curl -i -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Neha Verma",
    "email": "neha.teamflow.2026@example.com",
    "designation": "Backend Developer",
    "salary": 45000
  }'
```

Expected success: `201 Created` and an `EmployeeResponse` body with the generated ID.

### List all

```bash
curl -i http://localhost:8080/api/employees
```

Expected success: `200 OK` and a JSON array.

### Find by ID

```bash
curl -i http://localhost:8080/api/employees/1
```

Expected success for an existing record: `200 OK`. A missing ID returns `404 Not Found`.

### Update by ID (full replacement-style request)

```bash
curl -i -X PUT http://localhost:8080/api/employees/2 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Neha Verma",
    "email": "neha.teamflow.2026@example.com",
    "designation": "Senior Backend Developer",
    "salary": 60000
  }'
```

Expected success: `200 OK`; the response includes the updated fields and retains ID `2`. The current API expects all four fields in a PUT request.

### Delete by ID

```bash
curl -i -X DELETE http://localhost:8080/api/employees/2
```

Expected success: `204 No Content` with no response body. A subsequent GET for the same ID should return `404 Not Found`.

## Manual verification log — 2026-11-06

| Check | Observed result | Status |
|---|---|---|
| Create employee (Neha) | HTTP 201; generated ID 2 returned | Verified |
| List employees | HTTP 200; Rahul ID 1 and Neha ID 2 returned | Verified before deletion |
| Find ID 1 | HTTP 200; Rahul details returned | Verified |
| Find nonexistent ID 999 | HTTP 404 | Verified |
| Update ID 2 | HTTP 200; designation changed to `Senior Backend Developer`, salary to `60000`, ID remained 2 | Verified |
| Update nonexistent ID 999 | HTTP 404 | Verified |
| Delete ID 2 | HTTP 204 with no body | Verified |
| Fetch deleted ID 2 | HTTP 404 | Verified |
| List after deletion | HTTP 200; only Rahul (ID 1) remained in the returned array | Verified |
| Invalid request validation on Employee API | HTTP 400 with field errors for name, designation, salary, and email | Verified |
| Duplicate email response | HTTP 409; generic message: `The request conflicts with existing data. Check for duplicate values such as email.`; `fieldErrors` is empty | Verified |
| Empty POST body | HTTP 400; `error: "Malformed JSON"`; generic request-body message; empty `fieldErrors` | Verified |
| Syntactically malformed POST JSON | HTTP 400; same `Malformed JSON` response as empty body | Verified |
| Valid Employee create (Aman Test) | HTTP 201; generated ID 5; response contained submitted name, email, designation, and salary | Verified |

## Current reliability notes

- The following Employee POST behaviors have been manually observed: valid body → 201; duplicate email → 409; Bean Validation failures → 400 with field errors; empty body → 400; malformed JSON → 400. Empty and malformed JSON currently share the same generic `Malformed JSON` response.
- Initial automated JUnit/Mockito/MockMvc coverage was added and the latest full Maven suite reported 42 passing tests on 2026-11-07; the Employee-specific service/controller counts remain 8 and 8. These tests cover the main service methods and MVC routes, but do not yet automate duplicate-email 409, empty/malformed-body 400, PUT-not-found at the controller layer, or PostgreSQL repository integration.
- The valid Employee creation test performed on 2026-11-06 returned generated ID `5`. The latest employee list was not re-fetched after this creation.

## Automated verification log — 2026-11-07

The project owner reported that the full Maven test suite completed successfully with **42 tests run, 0 failures, 0 errors, and 0 skipped**. The Employee-specific test classes still account for 16 of those tests; Project and relationship tests account for the rest.

| Test class | Automated coverage | Reported result |
|---|---|---:|
| `EmployeeServiceTest` | Create; get all; get by ID when found/not found; update when found/not found; delete when found/not found. Uses JUnit 5 and Mockito with a mocked `EmployeeRepository`. | 8 passed |
| `EmployeeControllerTest` | Create 201; get all 200; get by ID 200/404; update 200; delete 204/404; invalid create request 400. Uses `@WebMvcTest`, `MockMvc`, and a mocked `EmployeeService`. | 8 passed |
| `TeamflowBackendApplicationTests` | Spring application context loads with the configured application infrastructure. | 1 passed |
| **Full Maven suite (latest, 2026-11-07)** | Employee and Project CRUD plus Employee–Project association tests and context-load smoke test. | **42 passed; 0 failures; 0 errors; 0 skipped** |

Full-suite command (load the local database environment first because the context-load test initializes JPA/PostgreSQL):

```bash
source .env.local && ./mvnw clean test
```

The focused `EmployeeServiceTest` and `EmployeeControllerTest` suites can run without sourcing `.env.local`; they use a mock repository or MVC slice with a mock service and do not connect to PostgreSQL.

**Coverage limits — still open:**

- Automated HTTP coverage for duplicate-email conflict handling (409).
- Automated HTTP coverage for empty and malformed JSON request bodies (400).
- Controller-level PUT-not-found coverage (404).
- Repository/database integration tests against PostgreSQL, including the unique-email constraint.
- Broader end-to-end and security tests when authentication is implemented.

The manual verification log above remains the evidence for duplicate-email 409 and empty/malformed-body 400 behavior. Do not interpret the 17 passing tests as covering those unautomated scenarios.

## Important implementation notes

- `EmployeeCreateRequest` and `EmployeeUpdateRequest` are request DTOs. `EmployeeResponse` is the output DTO.
- `EmployeeService` maps between DTOs and the `Employee` JPA entity; controllers do not return entities directly.
- `GET /{id}` and `PUT /{id}` use `Optional` to distinguish a found record from a missing one; the controller returns 404 for an empty Optional.
- The current delete service checks `existsById(id)` and then calls `deleteById(id)`. This is a straightforward learning implementation; the check and delete are separate database operations and may race under concurrent requests.
- Duplicate emails are constrained at the database/entity mapping level. A duplicate-email POST using `rahul@gmail.com` was re-tested and returned HTTP 409 with a generic conflict message and no SQL/stack-trace details in the response. This verifies the API behavior; the exact exception-mapping implementation should still be checked against the current source when reviewing the code.
- Never place the real database password in this file, source code, screenshots, chat, or Git.


## Employee deletion while assigned to a Project — 2026-11-07

A manual reverse-direction relationship lifecycle check used Employee ID 9 (`TF Delete Employee Check`) and disposable Project ID 5 (`TF Employee Delete Check 20261107`). The pair was assigned before deletion.

| Check | Observed result | Status |
|---|---|---|
| Assign Employee 9 to Project 5 | `PUT /api/projects/5/employees/9` returned HTTP `204`; DBeaver join query returned one row for the pair | Verified |
| First Employee DELETE attempt | `DELETE /api/employees/9` returned HTTP `409 Conflict`; DBeaver showed the Employee, Project, and join row remained | Verified failure / no partial database change |
| Employee DELETE after local implementation adjustment | `DELETE /api/employees/9` returned HTTP `204 No Content` | Verified in Postman |
| Employee row after successful deletion | `SELECT * FROM employees WHERE id = 9` returned zero rows | Verified in DBeaver |
| Project row after Employee deletion | `SELECT * FROM project WHERE id = 5` returned one row (`TF Employee Delete Check 20261107`) | Verified in DBeaver |
| Join row after Employee deletion | `SELECT * FROM employee_project WHERE project_id = 5 AND employee_id = 9` returned zero rows | Verified in DBeaver |
| Follow-up `GET /api/employees/9` | Not captured for this scenario | Not verified |

The successful outcome confirms that deleting the Employee removed its association with Project 5 while preserving the Project. The final post-fix Java method/source diff was not re-shared in this checkpoint, so this documents observed API/database behavior rather than an independent source review. See `evidence/postman-delete-employee-204.png`, `evidence/dbeaver-employee-absent-after-delete.png`, `evidence/dbeaver-project-remains-after-employee-delete.png`, and `evidence/dbeaver-association-removed-after-employee-delete.png`.
