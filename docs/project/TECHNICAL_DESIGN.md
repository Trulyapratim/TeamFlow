# TeamFlow — Technical Design

> **Current through M5.3 (v3.4).** See [verified backend contracts](BACKEND_MILESTONES.md). Older status and route proposals below are historical. Management uses /api/employees and /api/projects, allocation uses /api/admin/allocations, and self-service uses /api/employee. React integration remains M6.

> **Current source/design alignment note (2026-12-01, v2.8):** M3.1 now has session-backed ID-only draft, read-only live review at `/draft/review`, and sorted-lock transactional multi-project confirm, with 6/6 PostgreSQL integration and 101/101 full suite passes reported by the owner. Route prefix is being normalized from code's singular `/api/admin/allocation` to canonical plural `/api/admin/allocations`; tests must rerun. Historical November design notes below are not present-tense implementation status. ADMIN security is still absent; defer non-local deployment.


**Documentation version:** 2.2  
**Status as of 2026-11-19 audit:** Source inspection confirms Employee and Project CRUD, direct association operations and safeguards, the transactional Project-row pessimistic lock, and two `@RepeatedTest(10)` concurrency scenarios. No current test execution was observed, so their latest results and the latest full suite remain unverified. Historical 47-test (2026-11-07) and one-test PostgreSQL (2026-11-10) runs are owner-reported. Multi-project session workflow, security, frontend and deployment are not implemented.  
**Last updated:** 2026-11-19

> **Verification update (2026-11-20, v2.3):** Owner-supplied terminal output confirms 20/20 PostgreSQL concurrency test executions and 67/67 clean Maven executions passed (0 failures, 0 errors, 0 skipped). See `evidence/postgresql-concurrency-full-suite-2026-11-20.md`. Earlier test-pending notes below are historical snapshots. The session-based bulk allocation workflow is still only designed, not implemented. Tested working-tree Git SHA is unknown.

> **Current code checkpoint (2026-11-30, documentation v2.7.1):** Earlier 2026-11-19 source-audit status below is preserved as historical. Since then, owner reports completion of M3.1 `AllocationDraftRequest` DTO validation (commit `854787e`) plus an `AllocationDraftService.validateReferences()` method that checks employee and each project via `existsById()`. Owner reports a focused 4/4 service test result and 75/75 full regression executions. The newest local service commit is `aa541ae` per the owner's `git log` output; it was not yet visible on GitHub feature branch at the last remote check (branch SHA `432ae81`). No `HttpSession` draft endpoint, live review, atomic confirmation, Spring Security, React UI or deployment exists yet. Proposed next work is `POST /api/admin/allocations/draft` with immutable IDs-only session storage and MVC tests; then GET/DELETE session lifecycle, live review and ordered-lock confirmation. See `CURRENT_STATE_2026-11-30.md` for precise evidence boundaries.

> This document records intended design, not claims about code that already exists. Items marked **Pending** must be confirmed before implementation or deployment.

## 1. Initialisation decisions and technology stack

The following toolchain choices are confirmed for the first implementation baseline (checked on 2026-11-01):

| Area | Selected choice | Notes |
|---|---|---|
| Language/runtime | Java 21 | Spring Boot 4.1.2 supports Java 17 through 27; verify the local JDK before running. |
| Backend framework | Spring Boot 4.1.2 | Stable release listed in the official Spring Boot documentation on 2026-11-01. |
| Build | Maven + Maven Wrapper | Use the wrapper committed with the project so builds do not depend on globally installed Maven. |
| Web layer | Spring MVC REST controllers | Use the Boot 4 MVC starter `spring-boot-starter-webmvc`; JSON APIs, not Thymeleaf pages. |
| Persistence | Spring Data JPA + Hibernate | JPA API with Hibernate as ORM implementation |
| Database | PostgreSQL | Use migrations for schema changes |
| Security | Spring Security | Session-based authentication; role-based authorization; CSRF protection |
| Frontend | React + Vite | Separate frontend source; communicate with REST API |
| Routing | React Router | Client-side routes |
| HTTP client | Axios or Fetch | Choose one and use consistently; Axios is the current proposal |
| Styling | Tailwind CSS | Use only if it speeds up a consistent, responsive UI |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc | Unit and integration/API tests |
| API exploration | Postman | Save a collection for repeatable manual checks |
| Version control | Git + GitHub | Feature-oriented commits and pull-request-style reviews, even if solo |
| Packaging | Docker | Containerize backend and, if useful, serve built frontend assets from it |
| Deployment | Cloud host to be selected | Compare current pricing, persistent database policy, sleep/limits, and deployment needs before deciding |

### Version policy

Spring Boot's dependency-management BOM will manage compatible Spring Framework, Spring Security, Spring Data JPA, Hibernate, and PostgreSQL-driver versions wherever possible. Do not independently override managed dependency versions without a documented reason. Re-check official compatibility documentation when upgrading. The selected Boot version and Java target are pinned in `backend/pom.xml`; the Maven Wrapper and frontend lockfile must be committed.

### Initial decision records

- **TD-11 — Spring Boot 4.1.2:** Selected because it is listed as a stable release in the official Spring Boot documentation on 2026-11-01.
- **TD-12 — Java 21:** Selected as the project language/runtime target. Spring Boot 4.1.2 requires at least Java 17 and supports Java through 27, so Java 21 is within the supported range.
- **TD-13 — Maven Wrapper:** Use the repository's wrapper for repeatable commands (`./mvnw` on macOS/Linux; `mvnw.cmd` on Windows). A globally installed Maven is not required.
- **TD-14 — Spring MVC starter:** Use `spring-boot-starter-webmvc` for the servlet-based REST API. This is the current Boot 4 starter shown in the official first-application tutorial.
- **TD-15 — Local PostgreSQL connection:** PostgreSQL 18.6 is running locally; Spring Boot 4.1.2 connected successfully to database `teamflow` as role `teamflow_app` through environment variables. No database secret is stored in source control.

Official references checked for these decisions: https://docs.spring.io/spring-boot/system-requirements.html and https://docs.spring.io/spring-boot/tutorial/first-application/.

## 1.1 Local database integration — verified

The local development database is PostgreSQL 18.6, installed under `/Library/PostgreSQL/18` on the developer's macOS machine. The local database is named `teamflow`; the application connects with the least-privilege login role `teamflow_app`, not the PostgreSQL superuser.

The Spring Boot application successfully connected using the following environment-variable contract (secret values are intentionally not documented):

| Environment variable | Purpose | Example non-secret value |
|---|---|---|
| `DB_URL` | JDBC connection URL | `jdbc:postgresql://localhost:5432/teamflow` |
| `DB_USERNAME` | Application database role | `teamflow_app` |
| `DB_PASSWORD` | Application database password | **Never write the value in documentation or commit it** |

The local `application.properties` uses placeholders, not a literal database password. Export the variables in the same shell session that starts Maven, or provide equivalent environment variables through the IDE run configuration. Do not paste secrets into chat, source code, or Git.

**Verified from startup logs:** HikariCP acquired a PostgreSQL connection; Hibernate identified PostgreSQL 18.6 and automatically selected `PostgreSQLDialect`; the JPA `EntityManagerFactory` initialised; Spring Boot started. Spring Data repository scanning later detected the Employee repository, and the Employee API successfully read and wrote records through PostgreSQL.

**Current persistence state:** The `Employee` JPA entity is mapped to the `employees` table. The current columns are `id`, `name`, `email`, `designation`, and `salary`; `salary` uses `BigDecimal` in Java and a precision/scale mapping equivalent to `NUMERIC(12,2)`. The entity uses a generated `Long` ID and a unique, non-null email column. `EmployeeRepository` extends `JpaRepository<Employee, Long>`.

**Configuration and schema policy:** The local project has used Hibernate schema update while learning. Do not rely on `ddl-auto=update` as the production migration process. Select and configure Flyway (or another migration tool) before treating persistent business schema changes as production-managed. Keep entity-to-response mapping in the service layer and return DTOs rather than JPA entities from REST controllers.

## 2. Application architecture

The first release will be a **modular monolith**: one Spring Boot application with clear business modules and one React frontend. It is not a microservices system.

### Request flow

```text
Browser
  |
  v
React application
  |  HTTP + JSON + session cookie + CSRF token
  v
Spring Security filter chain
  |  authentication / authorization / CSRF
  v
REST Controller
  |  validate DTO, call service
  v
Service layer
  |  business rules / transactions / mapping
  v
Repository layer (Spring Data JPA)
  |  JPA / Hibernate
  v
PostgreSQL
```

### Backend responsibilities

- **Controller:** HTTP endpoint mapping, input binding, validation trigger, status codes, and response DTOs. No business rules or direct repository calls.
- **Service:** use cases, business rules, authorization-sensitive checks where appropriate, transaction boundaries, and orchestration.
- **Repository:** database access and query definitions.
- **Entity:** persistence model and relationships.
- **DTO:** API request/response contracts. Avoid returning entities directly.
- **Security/config:** filter chain, session configuration, password encoding, CORS/CSRF setup, and bootstrap configuration.
- **Exception/common:** consistent API error shape and shared utilities.

### Current implementation and package conventions

The backend root package is `com.teamflow`. The health module is implemented, and the Employee and Project modules now provide the first two persistence-backed business features.

Current implemented module structure (based on the files and code discussed/verified):

```text
com.teamflow
├── TeamflowBackendApplication.java
├── health/
│   ├── controller/HealthController.java
│   ├── service/HealthService.java
│   ├── service/HealthMessageProvider.java
│   └── dto/
│       ├── HealthResponse.java
│       └── HealthMessageRequest.java
├── employee/
│   ├── controller/EmployeeController.java
│   ├── service/EmployeeService.java
│   ├── repository/EmployeeRepository.java
│   ├── entity/Employee.java  # inverse side: projects collection
│   └── dto/
│       ├── EmployeeCreateRequest.java
│       ├── EmployeeUpdateRequest.java
│       └── EmployeeResponse.java
├── project/
│   ├── controller/ProjectController.java
│   ├── service/ProjectService.java
│   ├── repository/ProjectRepository.java
│   ├── entity/Project.java  # owning side: employees collection and join table
│   ├── entity/ProjectStatus.java
│   └── dto/
│       ├── ProjectCreateRequest.java
│       ├── ProjectUpdateRequest.java
│       └── ProjectResponse.java
└── common/
    └── exception/GlobalExceptionHandler.java
```

The Project module has been implemented beyond CRUD with direct Employee assignment/removal operations. `Project` is the owning side of the Employee–Project association; `Employee` is the inverse side. The `allocation`, `auth`, and `security` modules remain planned, not implemented. Confirm exact filenames and package contents against the current repository before treating this as a complete source inventory. Do not create empty placeholder packages.

The health module exposes the following manually verified endpoints. The POST echo route is a temporary learning endpoint, not a core TeamFlow business API:

| Method | Endpoint | Request / response purpose |
|---|---|---|
| `GET` | `/api/health` | JSON health response containing `status: UP` and the application message |
| `GET` | `/api/health/message` | Health message response |
| `POST` | `/api/health/echo` | **Temporary learning endpoint:** accepts a JSON `HealthMessageRequest` and returns a JSON `HealthResponse` containing the submitted message |

The Employee module currently exposes these local development routes:

| Method | Endpoint | Behavior | Verified result |
|---|---|---|---|
| `POST` | `/api/employees` | Creates an employee from `EmployeeCreateRequest`; returns `EmployeeResponse` | HTTP 201 and generated ID verified |
| `GET` | `/api/employees` | Returns a list of employees mapped to `EmployeeResponse` | HTTP 200 with two records verified before the later delete |
| `GET` | `/api/employees/{id}` | Finds one employee by ID | ID 1 returned HTTP 200; nonexistent ID 999 returned HTTP 404 |
| `PUT` | `/api/employees/{id}` | Updates all four employee fields using `EmployeeUpdateRequest` | ID 2 update returned HTTP 200; nonexistent ID 999 returned HTTP 404 |
| `DELETE` | `/api/employees/{id}` | Deletes an employee by ID | ID 2 returned HTTP 204; subsequent GET of ID 2 returned HTTP 404 |

**Current route/security distinction:** These implemented routes use `/api/employees` and are not yet protected by Spring Security. The intended target routes in the API design below use `/api/admin/employees` for administrator operations. Treat the current routes as local development endpoints; reconcile paths and enforce ADMIN authorization before public deployment.

`EmployeeCreateRequest` and `EmployeeUpdateRequest` are Java records used as request DTOs. The `EmployeeUpdateRequest` source shared during implementation confirms `@NotBlank` on name, email, and designation; `@Email` on email; and `@NotNull`, `@DecimalMin("0.0")`, and `@Digits(integer = 10, fraction = 2)` on salary. The create DTO has Bean Validation annotations, but its exact current annotations should be checked against the repository before assuming they match the update DTO. `EmployeeResponse` represents output and includes the generated ID plus the four employee fields. The JPA entity is not returned directly from the controller.

`EmployeeService` owns the conversion and persistence workflow:

- Create: request DTO → new `Employee` entity → `EmployeeRepository.save()` → response DTO.
- List: `findAll()` → map each entity to a response DTO.
- Find by ID: `findById()` → `Optional.map()` to a response DTO; the controller maps an empty Optional to HTTP 404.
- Update: find the existing entity, change its fields, save it, and map it to a response DTO; no new entity is created for an update.
- Delete: the initial implementation used `existsById()` followed by `deleteById()`. The later manual lifecycle test exposed that deleting an assigned Employee needed association cleanup first; after a local implementation adjustment, the DELETE endpoint returned 204 and DBeaver confirmed the Employee row and join row were removed while the Project remained. The final post-fix service source was not re-shared in this checkpoint, so reconcile the exact current method in the repository. Review not-found and concurrent-delete behavior when hardening the service.

The Project module currently exposes these local development routes:

| Method | Endpoint | Behavior | Verification recorded |
|---|---|---|---|
| `POST` | `/api/projects` | Creates a project from `ProjectCreateRequest`; returns `ProjectResponse` | Focused MVC test asserts HTTP 201; a subsequent GET list showed persisted project ID 1 after the create flow |
| `GET` | `/api/projects` | Returns a list of `ProjectResponse` objects | HTTP 200 verified for an empty list and for a list containing project ID 1 |
| `GET` | `/api/projects/{id}` | Finds one project by ID | ID 1 returned HTTP 200; after deletion it returned HTTP 404 |
| `PUT` | `/api/projects/{id}` | Replaces the project's editable fields using `ProjectUpdateRequest` | HTTP 200 returned updated data; a subsequent GET confirmed persisted values |
| `DELETE` | `/api/projects/{id}` | Deletes a project by ID | HTTP 204; subsequent GET returned 404 and list returned `[]` |

`ProjectCreateRequest` and `ProjectUpdateRequest` are Java records. The shared source used during implementation applies `@NotBlank` to `projectName`; `@NotNull`, `@DecimalMin("0.00")`, and `@Digits(integer = 12, fraction = 2)` to `budget`; `@NotNull` to `startDate` and `status`; and `@NotNull` plus `@Positive` to `maxTeamSize`. `clientName` is currently optional. `ProjectResponse` exposes the entity's generated `id` as `projectId`. `ProjectStatus` currently defines `PLANNED`, `ACTIVE`, and `COMPLETED`.

`ProjectService` performs request-to-entity mapping, persistence calls, `Optional`-based lookup/update behavior, and entity-to-response mapping. `ProjectController` translates service results into 201, 200, 204, and 404 responses. These Project routes are local development endpoints and are not yet protected by Spring Security. Apply administrator authorization and reconcile public route prefixes before deployment.

**Relationship lifecycle verification boundary:** Manual DBeaver/Postman evidence confirms that explicit unassignment removes the join-table row while preserving both parent records (Project ID 2 and Employee ID 5). Both parent-deletion directions have now been manually checked. Deleting Project ID 4 while Employee ID 9 was assigned removed the Project and join row, preserved Employee 9, and a subsequent `GET /api/projects/4` returned 404; the Project DELETE response status was not captured. Deleting Employee ID 9 while assigned to Project ID 5 returned HTTP 204, removed Employee 9 and its join row, and preserved Project 5. These manual checks do not replace PostgreSQL-backed automated integration tests, and the final post-fix Employee service source still needs a code-level review.

The following package-by-feature structure remains the intended direction as additional modules are implemented:

```text
com.teamflow
├── common/
│   ├── exception/
│   ├── response/
│   └── config/
├── security/              # planned
├── auth/                  # planned
├── employee/              # implemented CRUD baseline
├── project/               # implemented CRUD baseline
└── allocation/             # planned
```

This is the agreed package-by-feature convention. Add only the packages/classes needed for the next feature; do not create empty placeholder packages. Keep the design understandable and avoid extra abstraction layers without a concrete need.

### Spring MVC request path

For the current unauthenticated health endpoint, the conceptual request path is:

```text
HTTP client / browser
  -> embedded Tomcat (servlet container)
  -> DispatcherServlet (Spring MVC front controller)
  -> DispatcherServlet consults HandlerMapping to select the handler method
  -> HandlerAdapter invokes the selected controller method
  -> for @RequestBody, an HttpMessageConverter deserializes JSON into a Java request DTO
  -> HealthController calls HealthService
  -> HealthService calls HealthMessageProvider (health GET) or echoes the submitted message (POST)
  -> an HttpMessageConverter serializes a Java response DTO as JSON
  -> HTTP response returned to client
```

When Spring Security is added later, its servlet filter chain will run before the DispatcherServlet and perform authentication/authorization/CSRF processing as configured. The high-level DispatcherServlet/HandlerMapping/HandlerAdapter/HttpMessageConverter roles have been discussed and partly observed. Detailed per-request log tracing and an independent MVC exercise remain open learning tasks.

## 3. Conceptual data model

### 3.1 Tables

#### `employees` (implemented baseline)

| Column | Type / mapping | Rules |
|---|---|---|
| `id` | BIGINT / Java `Long` | Primary key, generated with identity strategy |
| `name` | VARCHAR / Java `String` | Required (`@NotBlank` at the request boundary) |
| `email` | VARCHAR / Java `String` | Required and unique; request DTO also validates email format |
| `designation` | VARCHAR / Java `String` | Required (`@NotBlank` at the request boundary) |
| `salary` | NUMERIC(12,2) / Java `BigDecimal` | Required, nonnegative, up to 10 integer digits and 2 fraction digits |

The live local table uses the plural table name `employees` and the column name `name` (not the earlier conceptual `employee` / `employee_name` naming). Keep future migration scripts aligned with the entity mapping that is deliberately approved for the repository.

#### `project` (implemented CRUD baseline)

| Column | Type / mapping | Rules |
|---|---|---|
| `id` | BIGINT / Java `Long` | Primary key, generated with identity strategy |
| `project_name` | VARCHAR / Java `String` | Required (`@NotBlank` at the request boundary) |
| `client_name` | VARCHAR / Java `String` | Nullable; currently optional in create/update request DTOs |
| `start_date` | DATE / Java `LocalDate` | Required (`@NotNull` at the request boundary) |
| `budget` | NUMERIC(14,2) / Java `BigDecimal` | Required, nonnegative, up to 12 integer digits and 2 fraction digits |
| `max_team_size` | INTEGER / Java `Integer` | Required and positive (`@Positive` at the request boundary) |
| `status` | VARCHAR / `ProjectStatus` enum | Required; `PLANNED`, `ACTIVE`, `COMPLETED`; persisted using `EnumType.STRING` |

The current entity maps to the singular table name `project`. This is the implemented local mapping; keep future migration scripts aligned with it unless a deliberate rename is approved.

#### `user_account`

| Column | Type (indicative) | Rules |
|---|---|---|
| `id` | BIGINT | Primary key, generated |
| `username` | VARCHAR | Required, unique; email-format login identifier is proposed |
| `password_hash` | VARCHAR | Required; encoded password only |
| `role` | VARCHAR / enum | `ADMIN` or `EMPLOYEE` |
| `enabled` | BOOLEAN | Required |
| `employee_id` | BIGINT | Nullable unique FK to employee; null for standalone admin account |

**Account design note:** Keep authentication credentials out of the Employee entity. An employee account links to an employee record through a unique nullable foreign key. The administrator account can exist without an employee record. At account creation, enforce the chosen rule that the employee login identifier corresponds to that employee's email, or explicitly document a different username policy.

#### `employee_project` (implemented local mapping)

| Column | Type / mapping | Rules |
|---|---|---|
| `project_id` | BIGINT | Join column to `project.id`; owning-side join column |
| `employee_id` | BIGINT | Inverse join column to `employees.id` |
| Pair constraint | (`project_id`, `employee_id`) | A unique constraint is declared by the Project `@JoinTable` mapping to prevent duplicate pairs |

The `employee_project` table was created in the local PostgreSQL database and inspected in DBeaver. A filtered join query returned the Project 2 / Employee 5 pair after assignment, and the same query returned zero rows after the association was removed. Separate post-unassignment queries then confirmed that Project ID 2 (`TeamFlow Association Test`) and Employee ID 5 (`Aman Test`) both still exist. The exact primary-key/unique-constraint metadata has not yet been separately inspected in DBeaver; the entity mapping declares the pair uniqueness constraint.

### 3.2 Relationship diagram

```mermaid
erDiagram
    EMPLOYEE ||--o{ EMPLOYEE_PROJECT : assigned_to
    PROJECT  ||--o{ EMPLOYEE_PROJECT : has
    EMPLOYEE ||--o| USER_ACCOUNT : may_have

    EMPLOYEE {
      bigint id PK
      varchar name
      varchar email UK
      varchar designation
      numeric salary
    }
    PROJECT {
      bigint id PK
      varchar project_name
      varchar client_name
      date start_date
      numeric budget
      int max_team_size
      varchar status
    }
    EMPLOYEE_PROJECT {
      bigint employee_id PK, FK
      bigint project_id PK, FK
    }
    USER_ACCOUNT {
      bigint id PK
      varchar username UK
      varchar password_hash
      varchar role
      boolean enabled
      bigint employee_id FK, UK
    }
```

### 3.3 JPA relationship policy

The bidirectional mapping is implemented on both entities:

- `Project.employees` is the owning side. It uses `@ManyToMany(fetch = FetchType.LAZY)` and `@JoinTable(name = "employee_project", joinColumns = @JoinColumn(name = "project_id"), inverseJoinColumns = @JoinColumn(name = "employee_id"), ...)`.
- `Employee.projects` is the inverse side and uses `@ManyToMany(mappedBy = "employees", fetch = FetchType.LAZY)`.
- Both entity collections are `Set` collections initialized with `HashSet`.
- Project helper methods add/remove on the owning collection and synchronize `employee.getProjects()`. Employee helper methods delegate to the Project helper, keeping one owning-side implementation.
- The Project join-table mapping declares a unique constraint across `project_id` and `employee_id`; service-level duplicate checks also compare the employee ID before adding.
- The association is managed within `@Transactional` service methods. Since the Project entity is managed, adding/removing from its owning collection is persisted by Hibernate dirty checking; no explicit `save()` call is required for the association method.
- No `CascadeType.REMOVE` is configured on this many-to-many mapping. Manual verification confirms explicit unassignment removes the association row while preserving both parent records. Both parent-deletion directions are now manually verified: deleting Project 4 with Employee 9 assigned removed Project 4 and the join row while preserving Employee 9; deleting Employee 9 while assigned to Project 5 returned HTTP 204, removed Employee 9 and the join row, and preserved Project 5. The reverse Employee-deletion check initially returned HTTP 409 without partial database changes; after the local implementation was adjusted, the retry passed. The observed behavior is consistent with removing the Employee from each associated Project owning-side collection before deleting it within one transaction. The final post-fix Java source/diff was not re-shared for independent review, and dedicated PostgreSQL-backed automated integration tests for both deletion directions remain open.
- Avoid serializing entities directly because bidirectional relationships can create recursive JSON serialization and expose persistence details. Use DTOs and explicit mapping for API responses.

**Future evolution:** If an allocation later needs its own fields (allocation date, assigned role, percentage, hours, approval state, audit history), replace the direct many-to-many join with an explicit `Allocation` entity. Do not introduce that extra entity in the first version unless the requirement genuinely needs it.

## 4. Allocation workflow design

**M3.1 design and implementation status (updated 2026-11-10):** The full draft/review/confirm contract lives in `ALLOCATION_API.md`. The intended workflow remains one employee plus one or more project IDs, with a single current draft per HTTP session, live review, and one atomic confirmation. The existing direct single-project assignment path enforces idempotency, rejects new assignments to `COMPLETED` or full projects, and uses a pessimistic Project-row lookup. Project updates reject `maxTeamSize` below the current team size and use the same locked lookup; association removal also uses the locked lookup. These direct-path safeguards have focused unit/MVC coverage. A Testcontainers PostgreSQL integration test now verifies two concurrent direct service assignments competing for the final seat: one succeeds, one raises `AllocationConflictException`, and the final join-table count remains five. The session-backed draft/review/confirm workflow and all-or-nothing multi-project confirmation remain unimplemented. For future multi-project confirmation, acquire every selected Project row lock in ascending ID order before counting team members or validating status/capacity.



### Direct-assignment safeguard implementation checkpoint — 2026-11-07

The owner implemented and reported automated tests for the existing direct Project routes/service path:

- Repeating an existing employee/project assignment remains an idempotent success.
- A new assignment to a `COMPLETED` project throws `AllocationConflictException`.
- A new assignment is rejected when the current team size is already at `maxTeamSize`.
- A Project update cannot set `maxTeamSize` below the current assigned employee count; equality is allowed.
- `AllocationConflictException` is mapped to HTTP `409 Conflict`.
- The Project repository exposes `findByIdForUpdate()` with `@Lock(LockModeType.PESSIMISTIC_WRITE)`. The transactional assignment, Project update, and association-removal paths use this lookup.

Owner-reported verification: `ProjectServiceTest` 17 passed; `ProjectControllerTest` 13 passed; full Maven suite 47 passed, 0 failures, 0 errors, 0 skipped. Because the service tests use Mockito, this confirms application logic and the repository method interaction, not PostgreSQL's real lock behavior. A separate PostgreSQL-backed concurrency test must still prove that simultaneous transactions compete correctly for the final seat.
### Draft storage

Store a compact draft containing IDs only in the server-side HTTP session; never store detached JPA entities or Hibernate proxies. One draft exists per session; a valid new draft replaces it, and an invalid request leaves the previous draft untouched. Re-fetch employee and project records during draft creation, review, and confirmation. Until Spring Security is implemented, any allocation endpoints are local-development-only and must not be treated as ADMIN-protected.

Draft operations (indicative):

- `POST /api/admin/allocations/draft` — create or replace the current draft.
- `GET /api/admin/allocations/draft` — retrieve current draft and live review data.
- `POST /api/admin/allocations/confirm` — revalidate and persist.
- `DELETE /api/admin/allocations/draft` — discard draft (optional endpoint).

The draft must be cleared on successful confirmation and on logout/session invalidation.

### Confirmation algorithm (conceptual)

1. Require an authenticated administrator.
2. Read the draft from the current session.
3. Validate that the employee and all selected projects still exist.
4. Reject duplicate project IDs in the request/draft.
5. Load current project status, current assignments, and capacity.
6. Reject completed projects.
7. Reject any employee/project association that already exists.
8. Reject projects that would exceed capacity.
9. Persist all associations within one transaction.
10. Clear the draft only after successful commit and return the final allocation view.

**Concurrency:** A plain count-then-insert can race. The chosen baseline is `PESSIMISTIC_WRITE` locking on all selected Project rows in ascending ID order before status/capacity checks. Project updates to `status` or `maxTeamSize` must use the same locking discipline. A transaction alone does not automatically prevent every race. Add a PostgreSQL-backed test for competing confirmations against the last slot. See `ALLOCATION_API.md` for the full contract and response DTO baseline.

## 5. API design outline

### 5.1 Implemented local Employee API (development baseline)

These routes are implemented and manually verified, but they are not yet protected by Spring Security. They are a learning/development baseline, not the final public API contract.

| Method | Route | Success status | Not-found behavior |
|---|---|---:|---|
| `POST` | `/api/employees` | `201 Created` | Not applicable |
| `GET` | `/api/employees` | `200 OK` | Empty JSON list when there are no employees |
| `GET` | `/api/employees/{id}` | `200 OK` | `404 Not Found` |
| `PUT` | `/api/employees/{id}` | `200 OK` | `404 Not Found` |
| `DELETE` | `/api/employees/{id}` | `204 No Content` | `404 Not Found` |

Manual verification on 2026-11-06: create returned 201; list returned 200 with two records before deletion and returned 200 with only ID 1 immediately after ID 2 was deleted; find-by-ID returned 200 for ID 1 and 404 for ID 999; update returned 200 for ID 2 and 404 for ID 999; delete returned 204 for ID 2 and a subsequent GET returned 404. Employee create validation returned 400 with field-level errors. A duplicate-email POST returned 409 Conflict with a generic message. Empty and malformed request bodies each returned 400 with the same safe `Malformed JSON` response. A later valid create returned 201 and generated ID 5. The list was not queried again after that latest create.

The implemented local route prefix `/api/employees` differs from the intended authenticated administrator prefix `/api/admin/employees` below. Before deployment, align the routes and require ADMIN authorization. Do not treat the current unauthenticated routes as production-ready.

### 5.2 Implemented local Project and association API (development baseline)

The Project CRUD routes are implemented under `/api/projects`. Direct Employee–Project association endpoints are now also implemented:

| Method | Route | Behavior | Verification |
|---|---|---|---|
| `PUT` | `/api/projects/{projectId}/employees/{employeeId}` | Idempotently adds an Employee to a Project; no request body | Postman HTTP 204; DBeaver join query showed the pair in `employee_project` |
| `DELETE` | `/api/projects/{projectId}/employees/{employeeId}` | Removes the association if present; no request body | Postman HTTP 204; the same DBeaver query returned zero rows afterward |

If either parent record is missing, the service returns `false` and the controller returns HTTP 404. If both records exist, the service treats an already-present assignment (PUT) or already-absent link (DELETE) as a successful no-op. The direct endpoints do not implement draft/review/confirm, completed-project rejection, team-capacity limits, bulk atomicity, or concurrency control.

These routes use the current local-development `/api/projects` prefix and are not yet protected by Spring Security. Do not expose them publicly before authorization is implemented.

### 5.3 Target API outline

Use a consistent `/api` prefix. These routes are an initial contract and may be refined before implementation.

| Feature | Method | Route | Access |
|---|---|---|---|
| Login | POST | `/api/auth/login` | Public |
| Current user | GET | `/api/auth/me` | Authenticated |
| Logout | POST | `/api/auth/logout` | Authenticated |
| CSRF token | GET | `/api/auth/csrf` | Public/session bootstrap, final design to confirm |
| Employee list | GET | `/api/admin/employees` | ADMIN |
| Employee create | POST | `/api/admin/employees` | ADMIN |
| Employee detail | GET | `/api/admin/employees/{id}` | ADMIN |
| Employee update | PUT | `/api/admin/employees/{id}` | ADMIN |
| Employee delete | DELETE | `/api/admin/employees/{id}` | ADMIN |
| Project list | GET | `/api/admin/projects` | ADMIN |
| Project create | POST | `/api/admin/projects` | ADMIN |
| Project detail | GET | `/api/admin/projects/{id}` | ADMIN |
| Project update | PUT | `/api/admin/projects/{id}` | ADMIN |
| Project delete | DELETE | `/api/admin/projects/{id}` | ADMIN |
| Allocation draft | POST | `/api/admin/allocations/draft` | ADMIN |
| Read draft | GET | `/api/admin/allocations/draft` | ADMIN |
| Confirm allocation | POST | `/api/admin/allocations/confirm` | ADMIN |
| Discard draft | DELETE | `/api/admin/allocations/draft` | ADMIN |
| Allocation list | GET | `/api/admin/allocations` | ADMIN |
| My profile | GET | `/api/employee/me` | EMPLOYEE |
| My projects | GET | `/api/employee/my-projects` | EMPLOYEE |

Use appropriate HTTP status codes and a consistent error response. Exact response JSON schemas will be documented once DTOs are designed.

## 6. Security design

### Session-based authentication

- Use Spring Security authentication support and a database-backed user lookup.
- Use a `PasswordEncoder` such as BCrypt or another supported adaptive password encoder.
- Never store or return plaintext passwords.
- Let Spring Security manage the authenticated session and session fixation protection.
- Invalidate the session on logout.
- Keep session cookies `HttpOnly`; use `Secure` in production; configure `SameSite` deliberately.
- Use CSRF protection for browser requests authenticated by cookies. The React client must obtain and send the CSRF token on state-changing requests.
- Do not store session IDs or credentials in localStorage.

### Roles and authorization

- `ADMIN`: employee/project/allocation administration.
- `EMPLOYEE`: only their own profile and project assignment endpoints.
- Enforce access at the backend. Hiding React controls is not security.

### Cross-origin deployment

Preferred initial deployment: serve the React build and API from the same origin, if the selected host/build arrangement supports it cleanly. If frontend and backend are deployed on different origins, explicitly configure credentialed CORS, allowed origins, cookie attributes, and CSRF token handling. Do not use wildcard origins with credentialed requests.

### Request logging filter

A custom `OncePerRequestFilter` may log request ID, method, path, response status, and duration. It must not log passwords, cookies, session IDs, CSRF tokens, authorization headers, or sensitive employee data.

## 7. Validation and error handling

- Use Bean Validation annotations on request DTOs (`@NotBlank`, `@Email`, `@Positive`, `@DecimalMin`, etc. where appropriate).
- Keep business-rule validation in services.
- Use `@RestControllerAdvice` for consistent error responses.
- Distinguish malformed input, validation failures, missing records, conflicts, and unauthorized/forbidden access.
- Do not return stack traces or internal SQL details to clients.

A consistent error body can initially contain: `timestamp`, `status`, `errorCode`, `message`, `path`, and optional field-level validation errors. Final schema to be confirmed during implementation.

### Current validation implementation (learning module)

The temporary `POST /api/health/echo` endpoint currently accepts a `HealthMessageRequest` DTO with `message` and `source` fields. The request uses `@Valid @RequestBody`; `message` is constrained with `@NotBlank` and `@Size(min = 5)`, and `source` is constrained with `@NotBlank`.

`GlobalExceptionHandler` is annotated with `@RestControllerAdvice` and handles `MethodArgumentNotValidException`. It groups `FieldError` messages into `Map<String, List<String>>` and returns an `ApiErrorResponse` with HTTP 400. The observed response shape is:

```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Please correct the invalid fields",
  "fieldErrors": {
    "message": ["Message must contain at least 5 characters"],
    "source": ["Source is required"]
  }
}
```

The `GlobalExceptionHandler` also handles `HttpMessageNotReadableException` and returns HTTP 400 with `error: "Malformed JSON"`, a generic message asking for a valid JSON request body, and an empty `fieldErrors` map. This path was manually verified by sending syntactically invalid JSON and by sending a request with no body. Both cases return HTTP 400 through the same unreadable-body handler. Valid JSON, field-validation failures (including multiple violations on one field), malformed JSON, and a missing request body have all been manually tested through Postman.

This is currently a learning implementation, not yet the final error contract for all TeamFlow APIs. The Employee POST endpoint has manually exercised missing and malformed bodies (400) and duplicate-email conflict behavior (409). Initial automated MVC coverage now verifies invalid-field validation (400), while automated 409, missing/malformed-body, JSON type-mismatch, and security-failure coverage remain follow-up work.

### Employee API validation and persistence-conflict manual results (2026-11-06)

- An invalid `POST /api/employees` request returned HTTP 400 with field-level messages for `name`, `designation`, `salary`, and `email`.
- A POST using the already-stored email `rahul@gmail.com` was re-tested and returned HTTP 409 Conflict. The response was `{"status":409,"error":"Conflict","message":"The request conflicts with existing data. Check for duplicate values such as email.","fieldErrors":{}}`.
- An empty POST body returned HTTP 400 with `error: "Malformed JSON"` and the message `Please provide a valid JSON request body`. Syntactically incomplete JSON returned the same HTTP 400 response.
- A valid POST for `Aman Test` returned HTTP 201 and an `EmployeeResponse` with generated ID 5.
- These are manual cURL observations. A later source review shared `GlobalExceptionHandler` with a `DataIntegrityViolationException` handler returning 409, and the manual duplicate-email request confirmed the observed HTTP contract. A service-level `existsByEmail` check may improve the user-facing message later, but the database unique constraint must remain the final safeguard against concurrent requests.

## 8. Testing strategy

### Current automated baseline — 2026-11-07 (after M3.1 direct safeguards)

The project owner reported the following complete Maven result:

```text
Tests run: 47, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Command reported by the owner:

```bash
source .env.local && ./mvnw test
```

| Test class | Current reported count | Coverage boundary |
|---|---:|---|
| `EmployeeServiceTest` | 8 | JUnit 5/Mockito service tests; repositories mocked |
| `EmployeeControllerTest` | 8 | MVC tests using MockMvc and a mocked service |
| `TeamflowBackendApplicationTests` | 1 | Spring application-context smoke test |
| `ProjectServiceTest` | 17 | Project CRUD, direct relationship operations, status/capacity checks, and capacity-update boundary; repository mocked |
| `ProjectControllerTest` | 13 | Project API MVC tests, including HTTP 409 mapping; service mocked |
| **Full Maven suite** | **47 passed** | **0 failures, 0 errors, 0 skipped** |

The current focused Project results are 17/17 service tests and 13/13 controller tests. The full-suite total supersedes the earlier 42-test baseline. All counts and test outputs were supplied by the project owner; the assistant did not independently run Maven against the owner's local repository.

**Coverage boundary:** The Mockito/MVC suites do not prove PostgreSQL row-lock serialization or repository SQL behavior under concurrency. The dedicated `ProjectConcurrencyIntegrationTest` supplies PostgreSQL-backed evidence for one direct single-project final-seat assignment race and verifies the resulting join-table count. Broader database integration coverage (including concurrent capacity updates, multi-project confirmation, and rollback of a partially failed bulk confirmation) remains open. The manual relationship lifecycle checks are recorded separately in `BUILD_TRACKER.md` and `PROJECT_API.md`.

### Unit tests

- Service validation for employee/project rules.
- Allocation duplicate, completed-project, and capacity checks.
- Transactional bulk allocation behavior.
- DTO validation and mapper behavior where meaningful.

### Repository/integration tests

- Employee/project persistence.
- Many-to-many join table behavior from both sides.
- Unique email and duplicate association constraints.
- Deletion behavior that removes join rows but preserves the opposite entity.

### API/security tests

- Public login route behavior.
- Unauthenticated access is rejected.
- ADMIN endpoints reject EMPLOYEE users.
- EMPLOYEE endpoints restrict data to the current employee.
- Login, session continuity, logout, and expired-session behavior.
- CSRF behavior on state-changing requests.

### Allocation edge cases

- Employee does not exist.
- Project does not exist.
- Duplicate project IDs in a draft.
- Existing employee/project assignment.
- Completed project.
- Exactly full project.
- Allocation exceeding capacity.
- Multi-project operation fails without partial persistence.
- Competing confirmations for the final slot.

## 9. Deployment design

Deployment provider is **Pending**. Before selecting one, compare current free/paid limits, persistent PostgreSQL availability, backups, region, logs, environment variables, custom domains, and expected cost.

Production configuration must be externalized:

- Database JDBC URL, username, and password.
- Session/cookie/security settings.
- Admin bootstrap credentials or secure one-time setup mechanism.
- Allowed origin(s), if cross-origin.
- Application profile and logging configuration.

Never commit production credentials, `.env` files containing secrets, or real user data.

## 10. Open decisions

| ID | Decision needed | Current proposal | Status |
|---|---|---|---|
| TD-01 | Exact Spring Boot version | Stable compatible release selected at setup; exact version pinned | Pending |
| TD-02 | Employee account provisioning | Admin-created account; safe initial password/reset policy | Pending |
| TD-03 | Employee deletion policy | Hard delete with association cleanup for first release; consider deactivation if audit/history becomes necessary | Local hard-delete behavior manually verified; product/audit policy review remains pending |
| TD-04 | Allocation concurrency control | Lock project rows during final validation/persistence | Direct single-project final-seat race verified with PostgreSQL integration test; capacity-update race and multi-project confirmation remain pending |
| TD-05 | Schema migration tool | Prefer Flyway or Liquibase; choose one before schema evolves | Pending |
| TD-06 | Frontend/backend production topology | Prefer same-origin deployment if practical | Pending |
| TD-07 | Hosting provider and database plan | Compare current terms and cost before choosing | Pending |
| TD-08 | Employee email/account identity invariant | Employee account username matches employee email | Pending |
| TD-09 | Password change/reset flow | Decide minimum safe workflow for demo users | Pending |
| TD-10 | Parent deletion with active assignments | Delete association rows but never cascade-delete the opposite parent; verify both deletion directions | Manual verification complete; PostgreSQL-backed integration tests pending |

## 11. Architecture decision record (ADR) log

### ADR-001 — Modular monolith for the first release

- **Status:** Proposed
- **Decision:** One Spring Boot backend with business modules, plus one React frontend.
- **Reason:** Appropriate complexity for the product and a strong learning foundation; avoids distributed-system overhead.

### ADR-002 — REST API and React frontend

- **Status:** Proposed
- **Decision:** Use JSON REST endpoints; React owns client-side navigation and UI state.
- **Reason:** The goal is to learn modern Spring Boot backend development rather than reproduce a Thymeleaf server-rendered application.

### ADR-003 — Session-based authentication

- **Status:** Proposed
- **Decision:** Use Spring Security with HTTP sessions, not JWT, for the first release.
- **Reason:** Preserves the exam requirement and teaches server-side session security.

### ADR-004 — Separate account credentials from employee profile

- **Status:** Proposed
- **Decision:** Store password hashes and roles in `user_account`; do not put a password field on `employee`.
- **Reason:** Separates authentication concerns from business profile data and avoids unsafe plaintext password storage.

### ADR-005 — Direct bidirectional many-to-many initially

- **Status:** Accepted and implemented at the local-development baseline.
- **Decision:** Use a bidirectional Employee–Project many-to-many association table; Project owns the `employee_project` join table and Employee uses `mappedBy`.
- **Reason:** Directly satisfies the current relationship requirement without adding an unnecessary Allocation entity. Evolve to an Allocation entity only when allocation-specific attributes are required.

### ADR-006 — DTOs at API boundaries

- **Status:** Proposed
- **Decision:** Do not expose JPA entities directly from REST controllers.
- **Reason:** Avoid recursive serialization, accidental field exposure, and coupling API contracts to persistence mappings.


### ADR-007 — Direct association endpoints as an incremental baseline

- **Status:** Accepted and implemented for local development.
- **Decision:** Provide direct `PUT` and `DELETE` routes under `/api/projects/{projectId}/employees/{employeeId}` for one association at a time.
- **Reason:** This creates a small, testable step for exercising the JPA relationship. Direct routes now also enforce idempotency, completed-project and capacity rules, and use a pessimistic Project-row lookup. A PostgreSQL-backed integration test verifies the direct final-seat assignment race. The session-backed draft/review/confirm workflow and multi-project atomic confirmation remain separate future work.


### PostgreSQL-backed concurrency verification checkpoint — 2026-11-10

`ProjectConcurrencyIntegrationTest.concurrentAssignments_shouldNotExceedProjectCapacity` passed against an isolated Testcontainers PostgreSQL 18.6 instance (`teamflow_test`). Two worker threads compete for the final seat in a Project configured with capacity five. The test asserts one successful service result, one `AllocationConflictException`, and exactly five `employee_project` rows. Hibernate's SQL log showed `FOR NO KEY UPDATE` for the Project row. This is service-level proof for the exercised direct-assignment scenario; it is not proof of concurrent HTTP requests, capacity-update-versus-assignment races, or multi-project confirmation. The session-backed allocation workflow remains unimplemented. The 47-test full suite result predates this integration test and must be rerun.

## 12. Source reconciliation annotation — 2026-11-19

- This source archive's root `pom.xml` pins Spring Boot 4.1.2 and `java.version=21` and includes Testcontainers 2.0.5.
- `ProjectRepository.findByIdForUpdate` is a JPA pessimistic-write query. `ProjectService` uses it in direct assignment, removal and Project update with transactions. No ordered multi-project lock acquisition exists.
- The source now contains two concurrency methods, each with ten JUnit repetitions. There is **no fresh run output** establishing that the capacity-update/assignment race passes, or that the complete suite passes.
- `spring.jpa.hibernate.ddl-auto=update`, SQL printing, and verbose MVC logs are local-development settings, not a production migration/logging strategy.
- The source archive has no Spring Security dependency/configuration, no React source or Docker/CI/migration assets.
- Technical decisions about the draft workflow have **not** changed. Refer to `CURRENT_STATE_2026-11-19.md` for the implementation ledger and `NEXT_MILESTONE_M3_1.md` for the next incremental work.

## M5.3 decisions

- TD-02, TD-08 and TD-09 use administrator provisioning, email-based employee usernames and mandatory initial password changes. Recovery by email is deferred.
- TD-03 removes linked accounts during employee deletion. Account versions invalidate existing authenticated sessions on their next protected API request.
- TD-05 uses a manual idempotent PostgreSQL upgrade for existing account tables pending a general migration tool. Fresh databases still use Hibernate.
- Employee and project searches use Spring Data specifications. Assignment rows use a parameterized join and a matching count query, with sort expressions selected from an allowlist. Existing collection routes still return arrays.
- TD-06 targets same-origin cookies. M6 should fetch CSRF before login and after each authentication transition, then request the current identity before rendering protected routes.
