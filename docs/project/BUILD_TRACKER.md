# TeamFlow — Live Build Tracker

## M5.3 · v3.4 — Page and filter directories and assignment reports

ADMIN GET /api/employees/search supports search across name, email and designation, exact designation and assigned. GET /api/projects/search supports project or client search, status and hasCapacity (open places and not completed). GET /api/admin/allocations supports employeeId, projectId, status and employee or project name search. Filters combine with AND. Text search is literal, trimmed and case-insensitive.

Each response contains content, page, size, totalElements, totalPages, first and last. Default page=0 and size=10 (1–100). Use sort=name,desc for example. Employee fields are id, name, email, designation, salary. Project fields are id, projectName, clientName, startDate, budget, maxTeamSize, status. Assignment fields are employeeId, employeeName, projectId, projectName, status. Default order and tie-breakers use ascending IDs, employee first for pairs. Invalid sort, bounds or filter types return 400. Existing employee and project lists remain arrays.

Final checks cover browser CSRF headers, session rotation, account migration replay and authenticated draft confirmation. Next milestone is M6 React integration.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 120, Failures: 0, Errors: 0, Skipped: 0


## M5.2 · v3.3 — Report project capacity and assignment membership

ADMIN GET /api/projects/{id}/employees and /api/employees/{id}/projects return arrays or 404 for absent parents. GET /api/admin/allocations lists assignment pairs (paged from M5.3). Project responses add assignedEmployeeCount, remainingCapacity and utilizationPercentage rounded to two decimals. Hibernate subselect fetching groups membership reads. Integration coverage authenticates an admin, creates and confirms a draft and reads both sides.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 118, Failures: 0, Errors: 0, Skipped: 0


## M5.1 · v3.2 — Expose employee self-service profile and projects

EMPLOYEE GET /api/employee/me returns own id, name, designation, email and salary. GET /api/employee/my-projects returns projectId, projectName, clientName, startDate and status ordered by project ID. Identity comes from the authenticated login. Unlinked accounts are forbidden.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 117, Failures: 0, Errors: 0, Skipped: 0


## M4.3 · v3.1 — Provision employee logins and revoke stale sessions

Set TEAMFLOW_BOOTSTRAP=true with TEAMFLOW_ADMIN_USERNAME and TEAMFLOW_ADMIN_PASSWORD for first startup only. Remove afterward. Existing admins are preserved. ADMIN POST /api/admin/employees/{employeeId}/account with initialPassword returns 201 and accountId. PATCH /api/admin/accounts/{accountId}/status accepts enabled. Employee usernames follow lowercase trimmed email. POST /api/auth/change-password requires currentPassword and newPassword (12+ characters, max 72 UTF-8 bytes). Change temporary passwords before business operations, then log in again. Account version checks reject stale sessions on the next API request. Employee deletion removes its login.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 116, Failures: 0, Errors: 0, Skipped: 0


## M4.2 · v3.0 — Authenticate JSON requests using HTTP sessions

GET /api/auth/csrf returns token and headerName. Send that header with cookies on every write. POST /api/auth/login with username and password returns username, role, employeeId and passwordChangeRequired, also available at GET /api/auth/me. Refresh CSRF after login and POST /api/auth/logout (204). Sessions expire after 30 idle minutes. Use prod profile over HTTPS. Missing authentication returns 401, forbidden roles and invalid CSRF return 403.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 115, Failures: 0, Errors: 0, Skipped: 0


## M4.1 · v2.9 — Implement database user lookup and BCrypt

Account usernames map to Spring roles and enabled flags. Before upgrading an existing database with user_accounts, back it up and run src/main/resources/db/migration/V1__account_sessions.sql once using psql with ON_ERROR_STOP. This manual, idempotent baseline adds password-change and session-version defaults. Empty databases use the existing Hibernate schema setup.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 114, Failures: 0, Errors: 0, Skipped: 0


## 2026-12-01 — M3.1 implemented; code published, final route fix outstanding (v2.8 latest)

- [x] Session-backed draft POST/GET/DELETE, DTO and reference validation, and per-session isolation.
- [x] Read-only live capacity review via GET `/draft/review`; failure reasons and aggregate eligibility.
- [x] Transactional bulk confirm, sorted project-row pessimistic locking, all-before-write validation and success-only session clear.
- [x] Owner-reported controller 14/14; review 4/4; confirmation service 2/2; PostgreSQL integration 6/6; full suite **101/101**, zero failures/errors/skips.
- [x] Git feature branch synchronized at `8c91165` (previous `e14004c` session code, `869db4f` documentation).
- [ ] **Release gate:** rename singular controller prefix to plural `/api/admin/allocations` and update MVC tests; rerun full regression.
- [ ] Apply complete documentation v2.8 ZIP under `docs/project/`, commit and push; open PR to main.
- [ ] Next: implement Spring Security and ADMIN authorization; endpoints are not production-secure yet.

The old tracker header and prior dated milestones below are retained as historical snapshots, **not current state**. See `CURRENT_STATE_2026-12-01.md` for the authoritative latest status.


**Tracker version:** 2.8  
**Last updated:** 2026-11-30\
**Overall status:** M3.1 DTO and employee/project reference validation implemented/reported green; 75/75 latest owner-reported regression executions. Session draft, review, confirm not implemented.\
**Previous commits:** DTO code `854787e`, v2.6 docs `432ae81`, local service validation code `aa541ae` (confirmed in owner-provided `git log -3 --oneline`; not yet verified on remote).\
**Current milestone:** M3.1 — HTTP session draft lifecycle next.\
**Next action:** Commit and push documentation v2.7.1 together with the local service commit `aa541ae`, verify the remote ref, and start TDD for session-backed draft POST.

## 2026-11-30 — M3.1 service-level reference validation (v2.7.1; latest)

- [x] Owner supplied `AllocationDraftService.validateReferences()` source: employee `existsById` first, then one `existsById` for each requested project. Missing records raise `NoSuchElementException`; no session or association writes.
- [x] Owner shared corrected four-test `AllocationDraftServiceTest` design (missing employee, missing project, one valid project, multiple valid projects) and reported **4/4 passing**.
- [x] Owner reported full Maven regression suite **75/75 passing**, 0 failures, 0 errors, 0 skipped. This is owner-supplied console summary, not assistant-executed tests.
- [x] Prior DTO code commit `854787e` and documentation v2.6 commit `432ae81` are known; user terminal transcript confirms the latter 34-file docs commit.
- [x] Owner supplied local `git log -3 --oneline` showing service commit `aa541ae` (`feat(allocation): validate employee and project references`) at `HEAD` of `feat/allocation-draft-validation`. Last checked GitHub feature branch remained `432ae81`: local commit exists, remote publication is **not yet verified**.
- [!] Final `@Service` annotation and formatted exception message were recommended and reportedly applied, but the final local source has not been re-inspected.
- [ ] Commit documentation v2.7.1, push the feature branch and verify remote SHA; current local service commit is `aa541ae`.
- [ ] Start next TDD increment: session-backed `POST /api/admin/allocations/draft`, IDs only, successful validation before session replacement, HTTP 200 response, zero database assignments.
- [ ] Add/test HTTP 404 handling for missing references; test per-session isolation and invalid-draft preservation before closing Step 2.
- [ ] Continue later with live review and atomic multi-project confirm. No ADMIN authorization is in place yet.

**Current source of truth:** `CURRENT_STATE_2026-11-30.md` and `ALLOCATION_API.md`; earlier entries below are historical observations and should not be mistaken for latest status.

## 2026-11-20 — M3.1 request validation code commit (v2.6; latest)

- [x] Owner pasted successful Git commit on branch `feat/allocation-draft-validation`: `854787ec521a75029bfa2c57349a25896fc30e3f`. Four Java files added; 193 lines inserted.
- [x] `git status --short` following commit produced no output (clean working tree).
- [x] Previous owner-reported regression checkpoint: 71/71 passing; focused DTO tests: 4/4 passing. The full successful 71-run log has not been supplied, and the final revised four-test source has not been re-reviewed individually.
- [!] `git add docs/project` failed because `docs/project/` did not exist. The later code commit still succeeded. No docs were committed.
- [ ] Copy this pack's `teamflow-docs/` contents to `docs/project/`, review and commit documentation separately; record docs commit SHA.
- [ ] Optional: re-review final revised four-test implementation; rerun full tests if exact post-commit test provenance is needed.
- [ ] Start service-layer employee/project existence validation with tests; no allocation session endpoints built yet.

## 2026-11-20 — DTO boundary tests and full-suite retry (v2.5; historical)

- [x] Inspected the owner's pasted Java for `AllocationDraftRequest`, `UniqueProjectIds`, `UniqueProjectIdsValidator`, and two initial DTO test methods. Built-in/container constraints and HashSet-based uniqueness appeared correct; reviewer recommended stronger duplicate message/path assertions and null employee/list boundary tests.
- [x] Owner-uploaded focused run after adding two tests: **4 run, 0 failures/errors/skips, BUILD SUCCESS** at 12:42:28 +05:30.
- [x] Initial full run: **71 run, 21 infrastructure errors**, triggered by unavailable Docker socket, not by assertion failure. All four DTO tests still passed.
- [x] Owner reports successful retry: **71 run, 0 failures, 0 errors, 0 skipped**. Detailed log of this successful retry not supplied.
- [x] New evidence note added: `evidence/allocation-draft-validation-71-tests-2026-11-20.md`.
- [ ] Review the **revised four-test source** and confirm exact path/message assertions and both null boundary cases.
- [ ] Synchronize the v2.5 docs with the repo, commit code/tests/docs and record the **new** commit SHA and clean working tree. Do not reuse `7d553f921ad9014f5dbc353e7cb4c020649e5be4` as the implementation commit.
- [ ] Next coding increment: service-level employee/project existence checks (with mocked repository tests), then session draft/review/confirm in later increments.

**Status boundary:** Request validation and test gate have owner-supplied passing evidence; complete session allocation functionality is not implemented. This is a reported workstation result, not an independent runtime execution.

## 2026-11-20 — Allocation DTO structural + duplicate validation (v2.4; historical)

- [x] Owner reports initial `AllocationDraftRequestTest`: 1 run, 0 failures/errors/skips.
- [x] RED phase demonstrated missing duplicate rejection: 2 runs, 1 assertion failure (`expected: <false> but was: <true>`), 0 errors.
- [x] GREEN phase owner-reported after custom Jakarta `@UniqueProjectIds` validator: 2 runs, 0 failures/errors/skips.
- [x] Regression command requested: `./mvnw clean test`. Owner reports **69 tests, 0 failures, 0 errors, 0 skipped**.
- [x] Evidence note created: `evidence/allocation-draft-validation-full-suite-2026-11-20.md`.
- [ ] Independently review the newly added DTO, annotation, validator and JUnit test source or diff; inspect edge-case coverage.
- [ ] Associate post-change code with a **new** Git SHA and commit refreshed documentation. The old clean baseline SHA is `7d553f921ad9014f5dbc353e7cb4c020649e5be4` and must not be represented as the implementation commit.
- [ ] Next feature: service-side existence checks for employee and project IDs, eventually preserving the current session draft when validation fails.

**Scope note:** The 69/69 result is an owner-provided Maven summary, not an assistant-executed run. Request DTO validation does not persist or session-store any allocation; no HTTP validation endpoint or multi-project commit has been verified. Keep the overall M3.1 milestone **in progress**.

## 2026-11-20 — Successful Docker-backed PostgreSQL test gate (v2.3)

- [x] Owner started Docker Desktop; `docker info` showed Docker server 29.4.3 and `docker ps` worked.
- [x] Focused command `./mvnw -Dtest=ProjectConcurrencyIntegrationTest test`: **20 run, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS** at 00:06:45 +05:30.
- [x] Full clean command `source .env.local` then `./mvnw clean test`: **67 run, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS** at 00:07:01 +05:30.
- [x] Testcontainers started a temporary PostgreSQL 18.6 database (`postgres:18-alpine`); Hibernate emitted PostgreSQL row-locking SQL.
- [x] Captured precise results and provenance in `evidence/postgresql-concurrency-full-suite-2026-11-20.md`.
- [ ] Record the actual tested working-tree Git SHA; match the executable code with the archived source snapshot and commit docs under `docs/project/`.
- [ ] Implement `AllocationDraftRequest` DTO validation and relevant tests. Session workflow is not yet built.

**Verification boundary:** The assistant inspected owner-provided terminal text, not the user's Docker/Maven runtime directly. Two repeated race scenarios passed; this is bounded evidence for those scenarios, not universal concurrency correctness. Mockito dynamic-agent warnings were non-blocking. Keep M3.1 **in progress** until full allocation functionality is implemented and tested.

## 2026-11-19 — Repository and documentation reconciliation (v2.2; historical audit)

- [x] Inspected uploaded source archive and documentation pack v2.1 as separate snapshots.
- [x] Confirmed the direct CRUD, association, locking, and business safeguard code is present.
- [x] Identified source/doc drift: `ProjectConcurrencyIntegrationTest` now declares **two** `@RepeatedTest(10)` scenarios; v2.1 only reports a prior one-test result and treats capacity-update-versus-assignment coverage as open.
- [x] Counted 47 plain `@Test` methods + 20 configured repeated executions. **This is not a runtime test result.**
- [x] Created `CURRENT_STATE_2026-11-19.md` and `NEXT_MILESTONE_M3_1.md` with the evidence ledger and learning-first plan.
- [ ] Copy `teamflow-docs/` into the code repository under `docs/project/`, commit code+docs, and record commit SHA.
- [x] Subsequently completed on 2026-11-20: focused PostgreSQL concurrency suite (20/20), see current checkpoint above.
- [x] Subsequently completed on 2026-11-20: full clean Maven suite (67/67), see current checkpoint above.
- [ ] Begin allocation draft DTO and validation tests after the verification gate.

**Historical verification note (as of Nov 19):** No Maven/Docker/PostgreSQL test execution happened during the v2.2 audit; the source ZIP has no `.git` metadata. The Nov 20 owner-provided successful runs now close the testing gate; see the current checkpoint above. Historical results below retain their original dates and evidence bounds.

## M3.1 — Allocation business rules and API boundary (design baseline opened 2026-11-07; updated 2026-11-10)

- [x] Recovered the existing product requirement: one employee is selected with one or more projects; a server-side session draft is reviewed and then confirmed.
- [x] Defined the business rules: IDs must be valid and unique; all records must exist; `PLANNED` and `ACTIVE` projects may receive allocations; `COMPLETED` projects may not; existing pairs and projects at capacity are conflicts; multi-project confirmation is all-or-nothing.
- [x] Defined session semantics: one draft per session; store IDs only; valid draft replaces the current one; an invalid request must not overwrite it; retain draft on failure; clear only after transaction commit.
- [x] Defined the initial DTO and endpoint contract in `ALLOCATION_API.md`.
- [x] Chose pessimistic project-row locking in ascending ID order as the concurrency baseline; Project status/team-capacity updates must follow the same locking discipline.
- [x] Inspected the current source conventions and implemented initial M3.1 safeguards in the existing Project service path: idempotent duplicate assignment, rejection of new assignment to `COMPLETED`, capacity enforcement, and prevention of reducing `maxTeamSize` below the current team size.
- [x] Added `AllocationConflictException` handling as HTTP 409 for allocation business conflicts; the owner-reported `ProjectControllerTest` suite includes 13 passing tests.
- [x] Added a `PESSIMISTIC_WRITE` Project repository lookup and wired the direct assignment, Project update, and association removal paths to use the locked lookup within transactional service methods.
- [x] Verified `ProjectServiceTest` — 17 tests passed, 0 failures, 0 errors, 0 skipped.
- [x] Verified `ProjectControllerTest` — 13 tests passed, 0 failures, 0 errors, 0 skipped.
- [x] Verified the complete Maven suite — 47 tests passed, 0 failures, 0 errors, 0 skipped (owner-reported 2026-11-07).
- [x] Added and ran `ProjectConcurrencyIntegrationTest` against an isolated Testcontainers PostgreSQL 18.6 database: two worker threads compete for one final seat; exactly one assignment succeeds, one is classified as `AllocationConflictException`, and the direct SQL join-table count is exactly five.
- [ ] Continue with allocation draft DTOs, session-backed draft endpoints, review, and atomic multi-project confirmation.

**Status boundary:** The session-backed allocation draft DTOs, controller, service, and session store have not been implemented. A `findByIdForUpdate()` pessimistic-lock query now exists for the existing direct single-project service paths, but this is not yet the ordered multi-project locking implementation required for allocation confirmation. No allocation-workflow-specific tests have been added. Authentication/ADMIN authorization is not implemented; endpoints under `/api/admin/allocations` must remain local-development-only until Spring Security is added.


## M3.1 — Direct-assignment safeguards implementation checkpoint (owner-reported, 2026-11-07)

- [x] Existing direct `PUT /api/projects/{projectId}/employees/{employeeId}` behavior remains idempotent for an already-existing pair.
- [x] A new assignment to a `COMPLETED` project is rejected with `AllocationConflictException`.
- [x] A new assignment is rejected when `currentTeamSize >= maxTeamSize`.
- [x] Project update rejects a requested `maxTeamSize` below the current assigned employee count; equality is allowed.
- [x] `AllocationConflictException` is mapped to HTTP `409 Conflict`; the focused Project controller suite passed.
- [x] A Project repository query using `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`findByIdForUpdate`) was added and the direct assignment, Project update, and association-removal paths were changed to use it within `@Transactional` service methods.
- [x] Owner-reported focused results: `ProjectServiceTest` 17/17 and `ProjectControllerTest` 13/13 passed.
- [x] Owner-reported full Maven result: 47 tests, 0 failures, 0 errors, 0 skipped; command used: `source .env.local && ./mvnw test`.

**Verification boundary:** The new concurrency test is a real PostgreSQL-backed service-level test for the specific single-project final-seat race. It verifies one success, one `AllocationConflictException`, and a final join-table count of five. It does not exercise the controller end-to-end, capacity-update-versus-assignment races, multi-project lock ordering, or atomic bulk confirmation. The complete Maven suite has not yet been rerun since the integration test was added. The multi-project allocation draft/review/confirmation workflow is not implemented.


## M3.1 — PostgreSQL concurrency integration checkpoint (owner-reported, 2026-11-10)

- [x] Docker Desktop engine started and verified (`docker version` showed Docker Engine 29.4.3; `docker run --rm hello-world` succeeded).
- [x] Added Testcontainers 2.0.5 JUnit Jupiter and PostgreSQL test dependencies; `./mvnw -DskipTests test-compile` and `./mvnw dependency:tree -Dincludes=org.testcontainers` both returned `BUILD SUCCESS`.
- [x] Placed `ProjectConcurrencyIntegrationTest.java` under `src/test/java/com/teamflow/project/integration/` (test-only dependencies are not available in `src/main/java`).
- [x] Testcontainers started `postgres:18-alpine`; Hibernate reported PostgreSQL server version 18.6 and datasource `teamflow_test`.
- [x] Hibernate SQL log showed the pessimistic project-row lookup generating PostgreSQL `FOR NO KEY UPDATE` SQL.
- [x] `concurrentAssignments_shouldNotExceedProjectCapacity` passed: two threads competed for the final seat in a project with capacity five; one service call was `ASSIGNED`, one was `CONFLICT`, and direct SQL confirmed exactly five rows in `employee_project` for that project.
- [x] Focused command `./mvnw -Dtest=ProjectConcurrencyIntegrationTest test`: 1 test, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS` (owner-supplied terminal output).
- [ ] Rerun the full Maven suite after adding the integration test and record the new aggregate count.
- [ ] Add coverage for assignment versus concurrent `maxTeamSize`/status update, repeat the final-seat scenario to check stability, and add controller-level integration coverage if required.
- [ ] The session-backed multi-project allocation draft/review/confirmation workflow and ordered multi-project locking remain unimplemented.

**Evidence:** `evidence/postgresql-concurrency-integration-2026-11-10.md`.

## Completed and verified
### Employee–Project relationship lifecycle — both parent-deletion directions (manual verification, 2026-11-07)

**Project deleted while an Employee was assigned**

- [x] Created disposable Project ID 4 (`TF Delete Project Check 20261107`) and used Employee ID 9 (`TF Delete Employee Check`).
- [x] Assigned Employee ID 9 to Project ID 4; Postman returned HTTP `204 No Content`.
- [x] Confirmed in DBeaver that the join query returned one row for Project ID 4 and Employee ID 9 before deletion.
- [x] After the deletion operation, `SELECT * FROM project WHERE id = 4` returned zero rows.
- [x] `SELECT * FROM employees WHERE id = 9` returned the Employee ID 9 record, confirming the employee survived Project deletion.
- [x] `SELECT * FROM employee_project WHERE project_id = 4 AND employee_id = 9` returned zero rows.
- [x] Follow-up `GET /api/projects/4` returned HTTP `404 Not Found`.
- [ ] The Project DELETE response status was not captured in the supplied screenshots; do not infer a specific status from the post-delete state.

**Employee deleted while assigned to a Project**

- [x] Created disposable Project ID 5 (`TF Employee Delete Check 20261107`); Employee ID 9 was the disposable employee record.
- [x] Assigned Employee ID 9 to Project ID 5; Postman returned HTTP `204 No Content`, and DBeaver showed one joined row for the pair.
- [x] Initial `DELETE /api/employees/9` attempt returned HTTP `409 Conflict`; all three database records (Employee 9, Project 5, and the join row) remained present after the failed attempt.
- [x] After the local deletion implementation was adjusted, `DELETE /api/employees/9` returned HTTP `204 No Content`.
- [x] `SELECT * FROM employees WHERE id = 9` returned zero rows.
- [x] `SELECT * FROM project WHERE id = 5` returned one row, confirming Project 5 survived.
- [x] `SELECT * FROM employee_project WHERE project_id = 5 AND employee_id = 9` returned zero rows, confirming association cleanup.
- [ ] A follow-up `GET /api/employees/9` returning 404 was not separately captured for this scenario.
- [ ] The final `EmployeeService.deleteEmployeeById` source after the successful retry was not re-shared; the runtime behavior is verified, but the final source diff has not been independently reviewed.

**Conclusion:** Both parent-deletion directions are manually verified for the database outcomes and opposite-parent preservation. The Employee DELETE API also returned 204 in the reverse scenario. These are local manual checks, not a substitute for automated PostgreSQL-backed integration tests. Evidence: see the `employee-delete` and `project-delete` screenshots listed in `evidence/README.md`.


### Project foundation and Spring MVC learning

- [x] Generated the Spring Boot Maven project and imported it into IntelliJ IDEA.
- [x] Standardised the base Java package to `com.teamflow`.
- [x] Started TeamFlow with embedded Tomcat on port 8080; resolved the earlier conflict with the separately installed Homebrew Tomcat service.
- [x] Created and manually verified the `health` module, including `GET /api/health` and `GET /api/health/message`.
- [x] Added the temporary learning endpoint `POST /api/health/echo` and practised JSON request deserialization and response serialization.
- [x] Practised constructor injection, Spring beans, `@Component`, `@Service`, `@RestController`, and bean lifecycle callbacks.
- [x] Implemented Bean Validation on the learning request DTO and a `GlobalExceptionHandler` for `MethodArgumentNotValidException` and `HttpMessageNotReadableException`.
- [x] Manually verified health/echo request cases: valid JSON (200), field validation failures (400, including multiple field errors), malformed JSON (400), and missing request body (400).
- [x] Enabled Spring MVC mapping trace logs and confirmed handler mappings at startup.

### PostgreSQL and JPA

- [x] Confirmed local PostgreSQL 18.6 at `/Library/PostgreSQL/18`.
- [x] Created/verified database `teamflow` and dedicated application role `teamflow_app`.
- [x] Added Spring Data JPA and the PostgreSQL JDBC driver.
- [x] Configured datasource credentials through `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`; no password value is recorded in documentation.
- [x] Verified HikariCP connection, PostgreSQL 18.6 metadata, Hibernate dialect detection, JPA `EntityManagerFactory` initialization, and successful Spring Boot startup.
- [x] Implemented the `Employee` JPA entity mapped to the `employees` table.
- [x] Implemented `EmployeeRepository extends JpaRepository<Employee, Long>`.
- [x] Verified repository scanning and application startup with the Employee repository present.
- [x] Inspected the `employees` table in DBeaver; after dropping and recreating an early learning table to clear stale columns, the expected columns were present: `id`, `name`, `email`, `designation`, and `salary`.

### Employee feature — implemented and manually verified

- [x] Created `EmployeeCreateRequest` and `EmployeeUpdateRequest` request records with Bean Validation constraints.
- [x] Created `EmployeeResponse` to keep the API response separate from the JPA entity.
- [x] Implemented service methods for create, list, find-by-ID, update, and delete.
- [x] Implemented controller endpoints under `/api/employees`.
- [x] `POST /api/employees`: manually verified HTTP `201 Created` and returned generated employee ID and fields.
- [x] `GET /api/employees`: manually verified HTTP `200 OK` and a JSON list containing Rahul (ID 1) and Neha (ID 2) before the later deletion test.
- [x] `GET /api/employees/1`: manually verified HTTP `200 OK` with Rahul's details.
- [x] `GET /api/employees/999`: manually verified HTTP `404 Not Found`.
- [x] `PUT /api/employees/2`: manually verified HTTP `200 OK`; Neha's designation and salary changed while ID 2 remained the same.
- [x] `PUT /api/employees/999`: manually verified HTTP `404 Not Found`.
- [x] `DELETE /api/employees/2`: manually verified HTTP `204 No Content`.
- [x] Follow-up `GET /api/employees/2`: manually verified HTTP `404 Not Found`, confirming ID 2 was no longer retrievable after deletion.

### Project feature — implemented and manually verified (2026-11-07)

- [x] Created `Project` JPA entity mapped to the singular table `project`, with generated `id`, `project_name`, nullable `client_name`, `start_date`, `budget`, `max_team_size`, and string enum `status` fields.
- [x] Created `ProjectStatus` enum values `PLANNED`, `ACTIVE`, and `COMPLETED`.
- [x] Created `ProjectCreateRequest`, `ProjectUpdateRequest`, and `ProjectResponse` records. The response exposes the entity ID as `projectId`; `clientName` is currently optional.
- [x] Created `ProjectRepository extends JpaRepository<Project, Long>`.
- [x] Implemented `ProjectService` create, list, find-by-ID, update, delete, and entity-to-response mapping methods.
- [x] Implemented `ProjectController` routes under `/api/projects` for create, list, find-by-ID, update, and delete.
- [x] Confirmed `GET /api/projects` initially returned HTTP 200 with an empty array before project creation.
- [x] After the create flow, confirmed the project appeared in `GET /api/projects` with generated ID 1 and the submitted project details. The separate POST terminal response was not retained in the chat; the automated controller test below verifies the HTTP 201 contract.
- [x] `GET /api/projects/1` returned HTTP 200.
- [x] Updated project ID 1; PUT returned HTTP 200 with the updated name (`TeamFlow Enterprise Platform`), budget (`300000.00`), max team size (`10`), and status (`PLANNED`).
- [x] Follow-up GET of project ID 1 returned the updated values, confirming persistence across requests.
- [x] `DELETE /api/projects/1` returned HTTP 204; the follow-up GET returned HTTP 404; `GET /api/projects` then returned HTTP 200 with an empty array.

### Employee–Project relationship — implemented and manually verified (2026-11-07)

- [x] Added a bidirectional `@ManyToMany` relationship between `Project` and `Employee`.
- [x] Made `Project.employees` the owning collection with `@JoinTable(name = "employee_project")`, `project_id` and `employee_id` join columns, and a declared unique constraint for the pair.
- [x] Added the inverse `Employee.projects` collection using `mappedBy = "employees"`.
- [x] Added relationship helper methods that keep both in-memory collections synchronized. The Employee helpers delegate to the Project owning side.
- [x] Avoided `CascadeType.REMOVE` across the many-to-many relationship.
- [x] Updated `ProjectService` to inject both `ProjectRepository` and `EmployeeRepository`; added transactional assign/remove use cases.
- [x] Added `PUT /api/projects/{projectId}/employees/{employeeId}` and `DELETE /api/projects/{projectId}/employees/{employeeId}`. These requests require no body and return 204 when both records exist, or 404 when either record is missing.
- [x] Made assignment idempotent at service level: a repeated assignment does not create a second in-memory association. Repeated removal is a no-op when both records exist but the relationship is already absent.
- [x] Verified compilation after the mapping/service/controller changes.
- [x] Verified manually with Postman: `PUT /api/projects/2/employees/5` returned HTTP 204; `DELETE /api/projects/2/employees/5` returned HTTP 204.
- [x] Verified PostgreSQL persistence in DBeaver: after assignment, a join across `employee_project`, `project`, and `employees` returned one row for Project ID 2 (`TeamFlow Association Test`) and Employee ID 5 (`Aman Test`).
- [x] Re-ran the same join query after removal; it returned zero rows, confirming the association row was removed.
- [x] Checked post-removal Employee ID 5 existence: DBeaver query `SELECT id, name, email FROM employees WHERE id = 5` returned one row (`Aman Test`, `aman.unique.20261106@example.com`). Evidence: `evidence/dbeaver-employee-remains-after-unassignment.png` (2026-11-07, 18:08 IST).
- [x] Checked post-removal Project ID 2 existence: DBeaver query `SELECT id, project_name FROM project WHERE id = 2` returned one row (`TeamFlow Association Test`). Evidence: `evidence/dbeaver-project-remains-after-unassignment.png` (2026-11-07, 18:08 IST).
- [x] Reconfirmed the filtered `employee_project` association query returned zero rows after unassignment; together, the results verify that removing the link did not delete either parent record.

### Post-unassignment parent-row survival checkpoint — 2026-11-07

- [x] DBeaver query `SELECT id, project_name FROM project WHERE id = 2` returned one row: Project ID 2, `TeamFlow Association Test`.
- [x] DBeaver query `SELECT id, name, email FROM employees WHERE id = 5` returned one row: Employee ID 5, `Aman Test`, `aman.unique.20261106@example.com`.
- [x] The filtered query against `employee_project` for `project_id = 2 AND employee_id = 5` returned zero rows after unassignment.

**Conclusion:** The direct unassignment operation removes the association row while preserving both parent records. This is a manual, local PostgreSQL verification based on DBeaver screenshots supplied by the project owner. It does not verify deletion of either parent while an assignment still exists; those two deletion scenarios remain open.

**Boundary:** This milestone implements direct association management only. It does not yet implement the full session-backed allocation draft/review/confirmation workflow, completed-project rejection, `maxTeamSize` enforcement, concurrent-capacity protection, or admin authorization.

## Employee endpoint reliability — manual verification checkpoint (2026-11-06)

- [x] Re-run `GET /api/employees` after deleting ID 2: HTTP `200`; at that point only Rahul (ID 1) remained in the returned list.
- [x] Send invalid `POST /api/employees` data: HTTP `400` with field-level errors for name, designation, salary, and email.
- [x] Send an empty body to `POST /api/employees`: HTTP `400` with `error: "Malformed JSON"` and the generic valid-body message.
- [x] Send syntactically incomplete JSON to `POST /api/employees`: HTTP `400` with the same safe malformed-body response.
- [x] Attempt to create an employee with an existing email (`rahul@gmail.com`): observed HTTP `409 Conflict`; response contains a generic conflict message and an empty `fieldErrors` object.
- [x] Create a valid employee (`Aman Test`, `aman.unique.20261106@example.com`): observed HTTP `201 Created`; PostgreSQL-generated ID `5` was returned.
- [x] Add and run initial automated Employee service and MVC/API regression tests; see the 2026-11-07 automated verification checkpoint below. Manual cURL checks remain separate evidence.
- [ ] Review the final Employee deletion method in the repository after the relationship-cleanup change; confirm not-found behavior and consider concurrent-delete handling. The final source was not re-shared in this checkpoint.

## Employee automated verification checkpoint — 2026-11-07

The project owner reported a successful full Maven test run:

```text
Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Breakdown reported from the test suites:

| Test class | Coverage | Result |
|---|---|---:|
| `EmployeeServiceTest` | 8 unit tests using JUnit 5 and Mockito: create; list; find by ID (found/not found); update (found/not found); delete (found/not found) | 8 passed |
| `EmployeeControllerTest` | 8 MVC tests using `@WebMvcTest`, `MockMvc`, and a mocked `EmployeeService`: create 201; list 200; find by ID 200/404; update 200; delete 204/404; invalid create request 400 | 8 passed |
| `TeamflowBackendApplicationTests` | Existing `@SpringBootTest` application-context smoke test | 1 passed |
| **Full Maven suite** | All currently discovered tests | **17 passed, 0 failures, 0 errors, 0 skipped** |

Run the full suite from a new macOS terminal after loading the local datasource environment:

```bash
source .env.local && ./mvnw test
```

The isolated Employee service and MVC slice tests do not require the `.env.local` database credentials. The full suite includes the `@SpringBootTest` context-load test, which initializes JPA and the configured PostgreSQL datasource, so it requires the database environment to be loaded.

**Coverage boundary:** This is an initial automated baseline, not exhaustive coverage. Automated tests for duplicate-email HTTP 409 mapping, empty/malformed JSON HTTP 400 handling, PUT-not-found at the controller layer, repository behavior against PostgreSQL, and end-to-end flows remain follow-up work. The manual cURL results recorded above still provide the evidence for duplicate-email and malformed/empty-body responses.

**M2.3 review decision:** The agreed review gate is satisfied: manual Employee reliability checks are complete, initial service and MVC/API automated tests pass, and the tracker records the results. M2.3 is therefore marked complete at this baseline. The follow-up coverage and concurrency review items remain explicitly open and should be addressed when they become relevant to the next implementation or release-hardening work.

**Evidence note:** The latest status codes and response bodies above are based on terminal output shared by the project owner on 2026-11-06. The repository source was not re-inspected during this documentation-only checkpoint, so the exact internal exception-mapping implementation is not independently confirmed here.

## Project CRUD automated verification checkpoint — initial baseline (2026-11-07)

The project owner reported that the focused Project test classes passed individually and that the final clean full Maven run completed with:

```text
Tests run: 33, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Test class | Coverage | Result |
|---|---|---:|
| `ProjectServiceTest` | 8 JUnit 5/Mockito unit tests: create; list; find by ID (found/not found); update (found/not found); delete (found/not found). `ProjectRepository` is mocked. | 8 passed |
| `ProjectControllerTest` | 8 MVC slice tests using `@WebMvcTest`, `MockMvc`, and `@MockitoBean`: create 201; list 200; find by ID 200/404; update 200/404; delete 204/404. `ProjectService` is mocked. | 8 passed |
| **Project test subtotal** | Focused service and controller tests | **16 passed** |
| **Full Maven suite** | EmployeeServiceTest (8) + EmployeeControllerTest (8) + TeamflowBackendApplicationTests (1) + ProjectServiceTest (8) + ProjectControllerTest (8) | **33 passed, 0 failures, 0 errors, 0 skipped** |

The full clean test command reported by the project owner was:

```bash
source .env.local && ./mvnw clean test
```

The Project service tests isolate business logic with a mocked repository. The Project MVC tests use a mocked service and do not exercise PostgreSQL repository persistence. The full suite includes the application-context smoke test, which initializes JPA and therefore uses the loaded local datasource environment.

**Coverage boundary:** Project CRUD has manual PostgreSQL-backed API verification and focused service/MVC tests. Dedicated `ProjectRepository`/PostgreSQL integration tests, API tests for invalid Project request bodies, and end-to-end tests remain follow-ups. The 33-test result does not imply that those unimplemented test layers are covered.

**Project CRUD review decision:** The Project CRUD implementation is complete at the current local-development baseline: all five operations were exercised through the running application; update persistence and delete behavior were rechecked with subsequent GET requests; the eight service tests, eight controller tests, and complete 33-test Maven suite passed. The next feature is the Employee–Project relationship, not more Project CRUD scaffolding.

**Evidence note:** The terminal outputs and test totals in this checkpoint were provided by the project owner. The assistant did not independently execute Maven against the owner's local repository or inspect the local PostgreSQL instance.

## Employee–Project automated verification checkpoint — 2026-11-07

The project owner reported a successful clean full Maven run:

```text
Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Command:

```bash
source .env.local && ./mvnw clean test
```

| Test class | Coverage | Result |
|---|---|---:|
| `EmployeeServiceTest` | Employee service CRUD behavior | 8 passed |
| `EmployeeControllerTest` | Employee MVC/API behavior | 8 passed |
| `TeamflowBackendApplicationTests` | Spring application-context smoke test | 1 passed |
| `ProjectServiceTest` | 8 Project CRUD tests + 5 relationship tests (assign both sides, duplicate assignment, remove both sides, missing project, missing employee) | 13 passed |
| `ProjectControllerTest` | 8 Project CRUD tests + 4 relationship endpoint tests (assign 204/404, remove 204/404) | 12 passed |
| **Full Maven suite** | All currently discovered tests | **42 passed, 0 failures, 0 errors, 0 skipped** |

The focused service and MVC tests use mocks; they do not replace dedicated repository/database integration tests. The actual join-table write/removal was separately verified manually through Postman and DBeaver as recorded above.

**Evidence note:** The test summary and manual database/API results were shared by the project owner. The assistant did not independently run Maven against the owner's local repository or connect to the local PostgreSQL instance.

## Open learning and engineering tasks

- [ ] Capture per-request DispatcherServlet logs and trace one request through Tomcat, DispatcherServlet, HandlerMapping, HandlerAdapter, Controller, Service, Repository, and response conversion.
- [ ] Revisit whether the temporary `POST /api/health/echo` learning endpoint should be removed before production.
- [ ] Review whether lifecycle demonstration console logs should remain.
- [ ] Confirm the local Java runtime/target alignment: previous logs showed Java 27 while Maven compiler target was 21.
- [ ] Confirm current `spring.jpa.open-in-view` configuration in the repository and keep the persistence boundary deliberate.
- [x] Verify that Project ID 2 and Employee ID 5 both remain after their link is removed; the two follow-up DBeaver screenshots and zero-row join-table result are recorded in the 2026-11-07 post-unassignment checkpoint above.
- [x] Manually verify deleting a Project with assigned employees and deleting an Employee with project assignments; both directions remove the matching join row while preserving the opposite parent. See the lifecycle checkpoint and screenshots above.
- [ ] Add PostgreSQL-backed automated integration tests for both parent-deletion directions, including rollback/error cases.
- [ ] Choose and configure Flyway (or another migration tool) before treating the schema as production-managed; current `ddl-auto=update` is a local learning convenience, not a production migration strategy.

## Remaining / not started

- [ ] Implement the documented allocation draft/review/confirmation workflow (`ALLOCATION_API.md`).
- [x] Enforce completed-project restrictions and `maxTeamSize` for the existing direct single-project assignment/update service paths (unit/MVC verified).
- [ ] Add PostgreSQL-backed integration/concurrency tests to verify real row-lock behavior and final-seat contention.
- [ ] Implement multi-project allocation confirmation with all-or-nothing transactional semantics and ordered locks.
- [ ] Session-based authentication and role-based authorization with Spring Security.
- [ ] React frontend, routing, forms, and dashboard.
- [ ] Automated end-to-end tests and repeatable API collection.
- [ ] Docker packaging, deployment, and production database setup.

## Current Employee API contract and manual evidence (2026-11-06)

| Method | Endpoint | Intended success response | Manually verified |
|---|---|---:|---|
| `POST` | `/api/employees` | `201 Created` + `EmployeeResponse` | Yes: valid create returned ID 5; duplicate email returned 409; invalid/empty/malformed requests returned 400 |
| `GET` | `/api/employees` | `200 OK` + list of `EmployeeResponse` | Yes: at the post-deletion checkpoint, only Rahul (ID 1) remained |
| `GET` | `/api/employees/{id}` | `200 OK` + `EmployeeResponse`; `404` if absent | Yes: ID 1 returned 200; ID 999 returned 404 |
| `PUT` | `/api/employees/{id}` | `200 OK` + updated `EmployeeResponse`; `404` if absent | Yes: ID 2 updated; ID 999 returned 404 |
| `DELETE` | `/api/employees/{id}` | `204 No Content`; `404` if absent | Yes: ID 2 returned 204, then GET ID 2 returned 404 |

**Observed data during manual testing:** Rahul (ID 1) remained with `rahul@gmail.com`; Neha Verma (ID 2) was created, updated to `Senior Backend Developer` with salary `60000`, and then deleted. The post-delete `GET /api/employees/2` returned 404, and the subsequent list request at that point returned HTTP 200 with only Rahul (ID 1). Later, a valid create request for `Aman Test` returned HTTP 201 with generated ID 5. A duplicate create using `rahul@gmail.com` returned HTTP 409 with a generic conflict message. Invalid field values, an empty body, and malformed JSON each returned HTTP 400. The latest list contents after creating ID 5 were not re-queried, so no claim is made about the current complete table contents.

**Current API scope warning:** These routes currently use `/api/employees` and have not yet been protected by Spring Security. The intended authenticated administrator routes in the design outline use `/api/admin/employees`. Do not expose the current unauthenticated employee-management routes publicly in a production deployment; reconcile the route prefix and authorization when Security is implemented.

## Environment and configuration notes

- Spring Boot project uses Maven Wrapper; on macOS, start the backend with `source .env.local` followed by `./mvnw spring-boot:run` in the same terminal session.
- `.env.local` contains local database environment variables and must remain untracked. Never share or document `DB_PASSWORD`.
- PostgreSQL executable used for local CLI checks: `/Library/PostgreSQL/18/bin/psql`.
- Application database: `teamflow`; application role: `teamflow_app`.
- Local JDBC URL: `jdbc:postgresql://localhost:5432/teamflow`.
- The project uses a dedicated application database role, not the PostgreSQL superuser.

## Review gate before starting Project CRUD — satisfied 2026-11-07

Do not start Project CRUD until the Employee reliability checks are complete or explicitly deferred with a reason. At minimum:

1. [x] Verify the list after deletion.
2. [x] Verify invalid request validation on the business endpoint.
3. [x] Handle the duplicate-email conflict as HTTP 409 and verify the response.
4. [x] Verify missing and malformed POST request bodies return HTTP 400.
5. [x] Add and run initial automated Employee service and MVC/API tests: 17 total tests in the full Maven suite passed (8 service, 8 MVC/controller, 1 context-load).
6. [x] Update the tracker with actual outputs, not expected outputs.
