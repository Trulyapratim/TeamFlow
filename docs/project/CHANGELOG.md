## v2.8 — 2026-12-01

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


- Promoted the **M3.1 allocation implementation checkpoint** after owner-reported 14/14 controller, 4/4 review service, 2/2 confirmation unit, 6/6 PostgreSQL integration, and **101/101 clean Maven regression** test executions. Source pushed at `8c91165` after `e14004c`.
- Documented confirmed read/confirm API split: `GET /draft` returns saved ID-only draft; `GET /draft/review` returns current database eligibility; `POST /confirm` commits transactionally, removing draft only on success.
- Reconciled canonical plural `/api/admin/allocations` route **as a required local refactor**: published source remains singular at `8c91165` and the route-specific tests must rerun before merging.
- Added `CURRENT_STATE_2026-12-01.md` and `evidence/allocation-m3-1-completion-2026-12-01.md` with precise verification provenance and security caveats.
- Repackaged **all** legacy documents and image evidence from v2.7.1 without deleting history, with ZIP paths now directly targeting `docs/project/` for root extraction.
- Set Spring Security authentication/ADMIN authorization as the next major milestone after docs and PR review.

## v2.7.1 — 2026-11-30

- Confirmed from the owner's local `git log -3 --oneline` that service-level reference validation was committed as **`aa541ae`** (`feat(allocation): validate employee and project references`) after docs commit `432ae81` and DTO commit `854787e`.
- Reconciled current-state and evidence notes across the full 37-member documentation pack. The last verified GitHub remote branch was still `432ae81`, so service push and upcoming documentation commit remain **pending**, not claimed as completed.
- Preserved all historical documentation and image evidence from v2.7 without alteration. Owner-reported 4/4 and 75/75 green test checkpoints remain unchanged; final post-refactor source was not independently re-inspected.

## v2.7 — 2026-11-30

- Rebuilt the **complete versioned documentation ZIP from v2.6** rather than distributing a standalone checkpoint note. Preserved every original v2.6 member including all historical Markdown references, Postman and DBeaver screenshots, and PostgreSQL evidence.
- Added `CURRENT_STATE_2026-11-30.md` and `evidence/allocation-reference-validation-2026-11-30.md` documenting the newly completed **service-level reference-validation increment**: employee-first and per-project existence checks, missing-record exceptions, 4/4 focused Mockito tests, and **75/75 owner-reported full regression** results.
- Added `evidence/git-commit-documentation-2026-11-20.md` recording the previously omitted **v2.6 docs Git commit** `432ae813b1a65db7d51c31f6e3497d30bcd1cdb9` after DTO code commit `854787e`.
- Updated `README.md`, `BUILD_TRACKER.md`, `NEXT_MILESTONE_M3_1.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, and `evidence/README.md` to surface the current checkpoint without destroying earlier dated notes.
- **Provenance gap:** owner stated a new local service commit was made but did not provide its SHA. On 2026-11-30 the GitHub feature branch still pointed to docs commit `432ae81`; do not claim the new service was pushed. Final post-refactor service source (`@Service` and exception wording) was not re-inspected. No session-backed workflow, ADMIN auth, React frontend, or bulk confirmation is claimed as implemented.
- **Next:** verify local service SHA/push, sync v2.7 ZIP into Git, then implement and test `POST /api/admin/allocations/draft` with IDs-only session state before live review and transactional confirmation.

## v2.6 — 2026-11-20

- Recorded the owner's successful code-only Git commit `854787ec521a75029bfa2c57349a25896fc30e3f` on `feat/allocation-draft-validation`: 4 new Java files, 193 insertions; final `git status --short` returned no entries.
- Clarified that `git add docs/project` failed because that directory had not been created; the code commit succeeded, but **documentation was not included**. A separate documentation commit is required.
- Updated active README, current-state report, build tracker, next-milestone header, evidence index, and 71-test evidence note to remove outdated claims that no new code SHA was known.
- Added `evidence/git-commit-dto-validation-2026-11-20.md` for exact source-control provenance and documentation-sync remediation.
- Retained evidence boundary: latest 71/71 full-suite success was supplied as a console summary; no full successful retry log or re-review of final four-test source was supplied. Service existence checks and draft/review/confirm remain pending.

## v2.5 — 2026-11-20

- Recorded owner's uploaded **4/4 focused DTO tests, BUILD SUCCESS** after adding two null boundary tests.
- Recorded the initial 71-test full-suite attempt blocked by Docker/Testcontainers (`21 errors, 0 assertion failures`) and the owner's successful full-suite retry (**71/71**, 0 failures/errors/skips). Infrastructure errors are not business logic assertion failures.
- Updated `CURRENT_STATE_2026-11-20.md`, `BUILD_TRACKER.md`, `NEXT_MILESTONE_M3_1.md`, `README.md`, and evidence index.
- Added `evidence/allocation-draft-validation-71-tests-2026-11-20.md` with provenance, test counts, error context and traceability gaps.
- Clarified source review scope: initial DTO and validator files plus original two-test source were pasted/reviewed; final revised four-test file and new code/doc commit hash are pending. Session draft/review/confirm remains unbuilt.

## v2.4 — 2026-11-20

- Recorded M3.1 DTO/duplicate-project-ID validation owner-reported TDD progression: initial 1/1 focused test, intentional RED duplicate rejection assertion failure (2 run, 1 failure, 0 errors), GREEN 2/2 focused tests, and 69/69 full clean Maven regressions (0 failures/errors/skips).
- Added `evidence/allocation-draft-validation-full-suite-2026-11-20.md`; updated latest current-state report, `BUILD_TRACKER.md`, `NEXT_MILESTONE_M3_1.md`, `ALLOCATION_API.md`, and `README.md`.
- Recorded prior reported clean Git baseline commit `7d553f921ad9014f5dbc353e7cb4c020649e5be4` separately from the **uncommitted/unidentified new DTO changes**. Do not attribute 69/69 to the previous baseline SHA.
- Updated DTO design note to allow custom Bean Validation annotation for duplicate IDs rather than assuming the check must live in a service helper. Existence checks remain a separate service responsibility.
- Kept source review, post-change commit ID, session endpoints, live review, and atomic bulk confirmation pending. Previous v2.3 runtime evidence remains intact.

## v2.3 — 2026-11-20

- Resolved the previously recorded Docker daemon startup blocker in the owner-supplied terminal evidence; Testcontainers successfully launched `postgres:18-alpine`.
- Recorded the focused PostgreSQL concurrency test result: 20/20 passed, no failures, errors or skips, `BUILD SUCCESS` at 00:06:45 +05:30.
- Recorded the full clean backend Maven result: 67/67 passed, no failures, errors or skips, `BUILD SUCCESS` at 00:07:01 +05:30.
- Added `CURRENT_STATE_2026-11-20.md` and `evidence/postgresql-concurrency-full-suite-2026-11-20.md`; refreshed the active tracker, next-milestone gate and main index. Retained the 2026-11-19 audit as an explicitly historical snapshot.
- Did not claim an implemented session draft/review/confirm feature or a verified source commit; the executed working-tree Git SHA is still needed. M3.1 remains in progress; next coding increment is draft input validation.
- Test output is supplied by the project owner. Assistant inspected logs but did not execute the owner's project.

## v2.2 — 2026-11-19

- Performed a static source audit against uploaded `TeamFlow-main (1).zip`, rather than assuming the 2026-11-10 documentation still reflected current Java test source.
- Reconciled the newly visible two `@RepeatedTest(10)` scenarios in `ProjectConcurrencyIntegrationTest`: last-seat assignment race and concurrent capacity-reduction/assignment race. Their **current test results are pending**, despite older 47-test and one-test historical successes.
- Created `CURRENT_STATE_2026-11-19.md` with evidence/status ledger, current API inventory, risks, and source-control limitations.
- Created `NEXT_MILESTONE_M3_1.md` with a test-verification gate, first coding task (allocation draft validation), and incremental draft/review/confirm acceptance criteria.
- Updated `README.md`, `BUILD_TRACKER.md`, `PROJECT_BRIEF.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, and evidence index without changing the underlying accepted allocation business requirements.
- This is a **documentation/audit milestone only**. No TeamFlow Java source was modified, no Maven/Postgres/Docker test was run by the assistant, and no passing result is asserted for the current source snapshot.
- The source ZIP contains no `.git` revision or docs; syncing these documents into Git and recording a SHA is a required next step.

## v2.1 — 2026-11-10

- Recorded Docker Desktop verification: Docker Engine 29.4.3 and `hello-world` container both ran successfully.
- Recorded Testcontainers 2.0.5 dependency installation; Maven test compilation and the Testcontainers dependency-tree check both succeeded.
- Recorded the first real PostgreSQL-backed concurrency integration test, `ProjectConcurrencyIntegrationTest.concurrentAssignments_shouldNotExceedProjectCapacity`, using the disposable `postgres:18-alpine` container (Hibernate reported PostgreSQL 18.6) and isolated `teamflow_test` database.
- Recorded the test result: 1 test passed, 0 failures, 0 errors, 0 skipped. Two worker threads competed for the last seat of a five-person project; assertions required exactly one successful assignment, one `AllocationConflictException`, and a final `employee_project` row count of five.
- Recorded Hibernate's PostgreSQL lock SQL (`FOR NO KEY UPDATE`) as runtime evidence that the pessimistic project-row lookup was used.
- Kept the scope boundary explicit: this proves the tested single-project service-level final-seat scenario, not all concurrency schedules, HTTP concurrency end-to-end, project-update-versus-assignment races, or multi-project draft confirmation.
- The previously reported 47-test full-suite result predates this integration test; the complete Maven suite still needs to be rerun.
- Updated `BUILD_TRACKER.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, `README.md`, and `evidence/README.md`; added a concise integration-run evidence record.
- Evidence is based on the project owner's pasted Maven/Testcontainers log; the assistant did not independently execute the owner's local repository or database.

## v1.9 — 2026-11-07

- Started M3.1 by recovering the allocation requirements already recorded in `PROJECT_BRIEF.md` and the conceptual workflow in `TECHNICAL_DESIGN.md`.
- Added `ALLOCATION_API.md` with the implementation-ready business-rule baseline, session draft lifecycle, initial endpoint contract, DTO shapes, status/error semantics, transaction boundaries, and concurrency strategy.
- Defined the first workflow as one employee plus one or more projects using the existing many-to-many join table; no separate Allocation entity is introduced until allocation-specific fields are required.
- Selected server-side session storage of IDs only; successful confirmation clears the draft only after the transactional service has returned (commit completed). Failed confirmation retains the draft.
- Selected pessimistic write locks on selected Project rows in ascending ID order for confirmation; Project status/team-capacity updates must use the same lock discipline to avoid racing with allocation.
- Updated `PROJECT_BRIEF.md`, `TECHNICAL_DESIGN.md`, `BUILD_TRACKER.md`, and `README.md`.
- Explicitly marked M3.1 as designed but not implemented. No allocation source files or tests were created or claimed in this documentation-only increment.
- Source repository review is the next prerequisite before code changes; Spring Security/ADMIN authorization is not implemented, so the planned admin endpoints remain local-development-only.

## v2.0 — 2026-11-07

- Recorded M3.1 implementation progress for the existing direct Project assignment/update paths: duplicate assignment remains idempotent; new assignments to `COMPLETED` or full projects are rejected; Project capacity cannot be reduced below the current assigned team size.
- Recorded the new `AllocationConflictException` → HTTP 409 mapping and the owner-reported 13 passing Project controller tests.
- Recorded the `PESSIMISTIC_WRITE` Project repository lookup (`findByIdForUpdate`) and its use in transactional assignment, Project update, and association-removal paths.
- Updated the Project API and Technical Design to distinguish implemented direct-assignment safeguards from the still-unimplemented session-backed allocation draft/review/confirm workflow.
- Recorded owner-reported test results: `ProjectServiceTest` 17/17, `ProjectControllerTest` 13/13, and the full Maven suite 47/47 (0 failures, 0 errors, 0 skipped).
- Explicitly retained the verification boundary: Mockito/MVC tests do not prove PostgreSQL row-lock serialization. An isolated PostgreSQL-backed concurrency test remains the next task; multi-project atomic confirmation is not implemented.
- Updated `BUILD_TRACKER.md`, `PROJECT_API.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, and `README.md`.
- Test results were supplied by the project owner; the assistant did not independently run Maven against the owner's local repository or connect to the local PostgreSQL database.

# TeamFlow Documentation Changelog

## v1.8 — 2026-11-07

- Closed the manual Employee–Project relationship lifecycle checkpoint for both parent-deletion directions.
- Recorded Project-deletion evidence: Project ID 4 was deleted while Employee ID 9 was assigned; Project 4 and the join row were absent afterward, Employee 9 remained, and `GET /api/projects/4` returned 404. The Project DELETE response status was not captured.
- Recorded reverse Employee-deletion evidence: Employee ID 9 was assigned to Project ID 5; the first DELETE attempt returned 409 and left all rows intact; after the local deletion implementation was adjusted, DELETE returned 204, Employee 9 was absent, Project 5 remained, and the join row was absent.
- Preserved the implementation-review boundary: the final `EmployeeService.deleteEmployeeById` source/diff was not re-shared after the successful retry, so the runtime behavior is verified but the final source is not independently audited in this checkpoint.
- Added four owner-supplied screenshots for the successful Employee-deletion scenario and updated `BUILD_TRACKER.md`, `EMPLOYEE_API.md`, `PROJECT_API.md`, `TECHNICAL_DESIGN.md`, `README.md`, and `evidence/README.md`.
- Set M3 Allocation Management as the next workstream. PostgreSQL-backed automated integration tests for both deletion directions remain open.
- Evidence is based on the project owner's Postman and DBeaver screenshots; the assistant did not independently run the application or query the local PostgreSQL database.

## v1.7 — 2026-11-07

- Recorded the manual Project-deletion scenario using disposable Project ID 4 and Employee ID 9.
- Recorded that the pair was assigned before deletion (Postman returned HTTP 204 and DBeaver showed the joined row).
- Recorded the post-delete DBeaver results: Project ID 4 absent, Employee ID 9 still present, and the filtered `employee_project` association absent.
- Recorded follow-up `GET /api/projects/4` returning HTTP 404. The supplied screenshots do not include the DELETE request response, so no DELETE status code is claimed from this evidence set.
- Added four owner-supplied screenshots to `evidence/` and updated `BUILD_TRACKER.md`, `PROJECT_API.md`, `TECHNICAL_DESIGN.md`, `README.md`, and `evidence/README.md`.
- Kept the reverse Employee-deletion scenario explicitly open; no claim is made yet that deleting an assigned Employee preserves the Project.
- Evidence is based on the project owner's screenshots; the assistant did not independently run the application or query the local PostgreSQL database.

## v1.6 — 2026-11-07

- Added a post-unassignment parent-row survival checkpoint based on two new DBeaver screenshots supplied by the project owner.
- Verified `SELECT id, project_name FROM project WHERE id = 2` returned Project ID 2 (`TeamFlow Association Test`) after unassignment.
- Verified `SELECT id, name, email FROM employees WHERE id = 5` returned Employee ID 5 (`Aman Test`, `aman.unique.20261106@example.com`) after unassignment.
- Combined these results with the previously captured zero-row `employee_project` query to confirm that unassignment removes the relationship while preserving both parent records.
- Updated `BUILD_TRACKER.md`, `PROJECT_API.md`, `README.md`, and `evidence/README.md`; added both new DBeaver screenshots to `evidence/`.
- Kept deletion-with-existing-assignment verification explicitly open for both Project and Employee. No deletion behavior or cascade policy is claimed as verified by this checkpoint.
- Evidence is based on the project owner's DBeaver screenshots; the assistant did not connect to the local PostgreSQL database or execute the queries independently.

## v1.5 — 2026-11-07

- Closed the initial Employee–Project relationship milestone at the local-development baseline: bidirectional `@ManyToMany` mapping, direct assignment/removal endpoints, focused automated coverage, and manual PostgreSQL join-table verification.
- Recorded `Project` as the owning side with `employee_project` join table (`project_id`, `employee_id`) and `Employee` as the inverse side using `mappedBy = "employees"`; both entity helpers keep the in-memory collections synchronized.
- Recorded that the mapping avoids `CascadeType.REMOVE` and declares a unique constraint for the project/employee pair. The database constraint metadata itself has not yet been separately inspected.
- Added `PUT /api/projects/{projectId}/employees/{employeeId}` and `DELETE /api/projects/{projectId}/employees/{employeeId}` to `PROJECT_API.md`; both require no request body, return 204 when both parent records exist, and return 404 when either record is missing.
- Recorded idempotent service behavior: duplicate assignment is a successful no-op, and removing an already-absent link is a successful no-op when both parent records exist.
- Updated Project test results: `ProjectServiceTest` now has 13 tests (8 CRUD + 5 relationship); `ProjectControllerTest` now has 12 tests (8 CRUD + 4 relationship endpoints).
- Recorded the project owner's full clean Maven result: 42 tests, 0 failures, 0 errors, and 0 skipped (`source .env.local && ./mvnw clean test`).
- Recorded manual verification: Postman assignment/removal requests returned 204; DBeaver showed one joined row for Project ID 2 / Employee ID 5 after assignment and zero rows after removal. A post-removal count check showed Employee ID 5 still exists. Project ID 2 survival after unassignment was not clearly demonstrated by the supplied result, so it remains a verification follow-up.
- Kept scope boundaries explicit: session-backed allocation draft/review/confirmation, completed-project checks, `maxTeamSize` enforcement, bulk atomicity/concurrency, Spring Security, frontend, deployment, repository integration tests, and delete-with-existing-assignment verification remain open.
- Updated `README.md`, `BUILD_TRACKER.md`, `TECHNICAL_DESIGN.md`, `PROJECT_BRIEF.md`, `PROJECT_API.md`, and the global full-suite reference in `EMPLOYEE_API.md`.
- Evidence is based on terminal test summaries, Postman responses, and DBeaver screenshots provided by the project owner; the assistant did not independently execute the project or connect to the local database.



## v1.4 — 2026-11-07

- Recorded the Project Management CRUD implementation: `Project` entity and `ProjectStatus` enum; create/update/response DTOs; `ProjectRepository`; `ProjectService`; and `ProjectController` under `/api/projects`.
- Recorded the current Project model and request rules: generated `id`, required project name/start date/budget/max team size/status, optional `clientName`, `BigDecimal` budget with `NUMERIC(14,2)`, positive `maxTeamSize`, and string-persisted statuses `PLANNED`, `ACTIVE`, and `COMPLETED`. `ProjectResponse` exposes the identifier as `projectId`.
- Added `PROJECT_API.md` with the local Project endpoint contract, request/response examples, manual verification evidence, automated test breakdown, and known limitations.
- Recorded the manual PostgreSQL-backed Project CRUD evidence: a created project appeared in the list as ID 1; GET-by-ID returned 200; update returned 200 and subsequent GET showed the updated values; delete returned 204, subsequent GET returned 404, and the final list returned an empty array.
- Recorded 8 `ProjectServiceTest` tests and 8 `ProjectControllerTest` tests. The project owner reported the full clean Maven suite as 33 tests, 0 failures, 0 errors, and 0 skipped (8 Employee service + 8 Employee controller + 1 context-load + 8 Project service + 8 Project controller).
- Updated `BUILD_TRACKER.md`, `TECHNICAL_DESIGN.md`, and `README.md`; Employee–Project relationship and allocation remain the next workstream.
- Kept verification boundaries explicit: the service/MVC tests use mocks; repository/database integration tests and Project invalid-request-body tests remain follow-ups. Project creation's persisted record was observed through GET-all; the separate manual POST response was not retained in the chat, while the automated controller test verifies the 201 contract.
- Evidence is based on the project owner's shared code excerpts, terminal outputs, and test summaries; the assistant did not independently execute code against the local repository or database.


## v1.3 — 2026-11-07

- Closed the M2.3 Employee persistence/CRUD milestone at the agreed initial automated-test baseline.
- Recorded the project owner's full Maven result: 17 tests run, 0 failures, 0 errors, and 0 skipped.
- Recorded the test breakdown: 8 `EmployeeServiceTest` cases (JUnit 5/Mockito), 8 `EmployeeControllerTest` cases (`@WebMvcTest`/MockMvc with a mocked service), and 1 `TeamflowBackendApplicationTests` Spring context-load test.
- Documented that focused service and MVC slice tests do not need PostgreSQL credentials, while the full suite needs `.env.local` because the context-load test initializes JPA and the datasource.
- Kept unautomated coverage explicit: duplicate-email 409, empty/malformed-body 400, controller PUT-not-found 404, and PostgreSQL repository integration tests remain follow-ups; manual cURL evidence remains valid separately.
- Updated `BUILD_TRACKER.md`, `EMPLOYEE_API.md`, `TECHNICAL_DESIGN.md`, and `README.md`. The next workstream is Project Management CRUD.
- Evidence is based on source excerpts and terminal results shared by the project owner; the assistant did not independently execute the tests against the local repository.

## v1.2 — 2026-11-06

- Reconciled the Employee API documentation with new manual cURL evidence: duplicate email now returns HTTP 409 Conflict with a generic, non-SQL error message.
- Recorded successful Employee creation with HTTP 201 and database-generated ID 5.
- Recorded that both an empty request body and syntactically malformed JSON return HTTP 400 with the same safe `Malformed JSON` response.
- Kept Employee CRUD status as manually verified, while leaving automated JUnit/Mockito/MockMvc coverage explicitly pending. M2.3 is therefore still in progress and its review gate is not yet fully satisfied.
- Corrected the earlier stale HTTP 500 notes and time-scoped the previous post-delete list result: the list showed only Rahul immediately after Neha was deleted; a later create added Aman Test as ID 5, and the list was not queried again afterward.
- Updated `BUILD_TRACKER.md`, `EMPLOYEE_API.md`, `TECHNICAL_DESIGN.md`, and `README.md`; strengthened the documentation checkpoint rule in `AI_COLLABORATION_PROTOCOL.md`.
- Evidence is based on terminal output provided by the project owner; source files and automated tests were not inspected or run during this documentation update.

## v1.1 — 2026-11-06

- Recorded the post-delete `GET /api/employees` result: HTTP 200 with only Rahul (ID 1) in the list after Neha (ID 2) was deleted.
- Recorded business-endpoint validation behavior: invalid `POST /api/employees` returned HTTP 400 with field-level errors for `name`, `designation`, `salary`, and `email`.
- Recorded the duplicate-email test: posting another employee with `rahul@gmail.com` returned HTTP 500 while the database unique constraint rejected the duplicate. This is now a tracked error-handling defect, not a passing test.
- Set the next technical fix: handle `DataIntegrityViolationException` in `GlobalExceptionHandler`, return HTTP 409 Conflict with a safe message, and verify the duplicate-email request again.
- Updated the build tracker, Employee API reference, README, and technical design to distinguish observed behavior from the intended conflict response.

## v1.0 — 2026-11-06

- Updated the live tracker from the PostgreSQL connection milestone to M2.3: Employee entity, repository, DTOs, service, controller, and CRUD operations are now implemented.
- Recorded the current `employees` table mapping: `id`, `name`, `email`, `designation`, and `salary`; clarified the difference from the earlier conceptual `employee_name` naming.
- Recorded all five implemented routes under `/api/employees` and the observed HTTP results: POST 201, GET list 200, GET-by-ID 200/404, PUT 200/404, and DELETE 204 followed by GET 404.
- Added `EMPLOYEE_API.md` with request/response examples, validation constraints, cURL commands, and a manual verification matrix.
- Updated technical design to distinguish current unauthenticated development routes from the intended `/api/admin/employees` routes that will be protected by Spring Security.
- Marked Employee request validation on business endpoints, duplicate-email conflict handling, post-delete list verification, and automated feature tests as pending rather than claiming they are verified.
- Recorded implementation notes for DTO-to-entity mapping, `Optional`, HTTP response handling, and the current check-then-delete implementation.

## v0.9 — 2026-11-05

- Recorded successful Spring Boot 4.1.2 to local PostgreSQL 18.6 connection using the dedicated `teamflow_app` database role and `teamflow` database.
- Recorded HikariCP connection success, automatic PostgreSQL dialect detection, database/schema metadata, and successful JPA `EntityManagerFactory` initialization.
- Recorded that zero JPA repositories is expected at this stage; no domain entities or tables have been created yet.
- Documented the environment-variable contract (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) and reiterated that secrets and real database data must never be committed.
- Added `spring.jpa.open-in-view=false` as a configuration follow-up and Flyway/Liquibase selection as a prerequisite to business schema changes.


## v0.8 — 2026-11-05

- Recorded the successful Postman test for a completely missing request body: HTTP 400 handled by the existing `HttpMessageNotReadableException` handler.
- Clarified that the unreadable-body handler currently covers both malformed JSON and a missing required body with a generic response.
- Set the next active workstream to local PostgreSQL discovery, database creation, datasource configuration, and Spring Data JPA setup.
- Kept detailed per-request DispatcherServlet log tracing open for a later review; startup mapping registration is not recorded as full request tracing.

## v0.7 — 2026-11-05

- Recorded successful end-to-end Postman verification of valid JSON (HTTP 200), multiple Bean Validation failures (HTTP 400), and malformed JSON (HTTP 400).
- Recorded custom `HttpMessageNotReadableException` handling in `GlobalExceptionHandler`, including the empty `fieldErrors` map for malformed request bodies.
- Kept M1 in progress: per-request DispatcherServlet tracing, missing-body/type-mismatch tests, and PostgreSQL setup remain open.

## v0.6 — 2026-11-05

- Recorded verified Bean Validation on the temporary echo request DTO using `@NotBlank` and `@Size(min = 5)`.
- Recorded global validation exception handling using `@RestControllerAdvice` and `@ExceptionHandler(MethodArgumentNotValidException.class)`.
- Recorded aggregation of multiple field errors using `Map<String, List<String>>`.
- Added the observed HTTP 400 validation response and clarified that the current error schema is a learning implementation, not yet the final API-wide contract.
- Kept M1 in progress because detailed per-request DispatcherServlet tracing, an independent MVC exercise, and PostgreSQL setup remain.

## v0.5 — 2026-11-05

- Recorded the initial health endpoints and POST JSON request/response round trip.
- Recorded the current package conventions and Spring MVC concepts discussed.
