# TeamFlow — Repository Reconciliation & State Audit

> **Historical snapshot:** This document records only what was known on 2026-11-19. A later owner-supplied test log on 2026-11-20 verifies 20/20 concurrency executions and 67/67 total tests. See `CURRENT_STATE_2026-11-20.md` and `evidence/postgresql-concurrency-full-suite-2026-11-20.md`.

**Audit date:** 2026-11-19  
**Documentation pack:** v2.2  
**Inputs inspected:** `TeamFlow-main (1).zip` (source archive; ZIP timestamps 2026-11-19) and `teamflow-documentation-pack-v2.1.zip` (prior docs dated 2026-11-10)  
**Evidence level:** Static inspection of all source paths and prior documents; earlier test/manual results are **owner-recorded**, not rerun in this audit.  
**Git commit:** Unknown; the uploaded repository ZIP contains no `.git` metadata. Record a commit SHA when syncing these docs into Git.

## Executive conclusion

TeamFlow is a Java 21 / Spring Boot 4.1.2 modular-monolith backend. Employee and Project CRUD, a bidirectional many-to-many association, direct single-project assignment/unassignment, capacity/status safeguards, central error mapping and a PostgreSQL pessimistic Project-row locking query **exist in the uploaded source**. Prior documents report manual PostgreSQL/API checks and 47 passing tests on 2026-11-07, followed by one passing PostgreSQL final-seat concurrency test on 2026-11-10. These are historical owner-reported results, **not a current full-suite pass**.

The newest code contains an expansion not reflected in v2.1: `ProjectConcurrencyIntegrationTest.java` has **two** scenarios, both annotated `@RepeatedTest(10)`:

1. `concurrentAssignments_shouldNotExceedProjectCapacity` — final-seat assignment versus assignment.
2. `concurrentCapacityUpdateAndAssignment_shouldPreserveCapacity` — capacity reduction versus final-seat assignment.

The archive also contains exactly 47 plain `@Test` methods in the application/employee/project context, MVC, and service classes, plus 20 configured executions from the two repeated scenarios. **67 is only the expected execution count if the entire suite runs normally; it is NOT a passing result.** No output for the two repeated scenarios in this version was provided. The 2026-11-10 one-test evidence does not verify these current repeated definitions.

**Highest priority:** Put v2.2 docs under version control with the source, rerun the current full test suite locally with Docker/PostgreSQL available, save results, then implement the session-backed allocation workflow incrementally. Do not begin React UI or public deployment yet.

## Implementation inventory — based on source, not assumptions

| Area | Status | Source / evidence |
|---|---|---|
| Spring Boot/Maven backend | Implemented | `pom.xml`; `TeamflowBackendApplication.java`; `src/main/resources/application.properties` |
| PostgreSQL/JPA configuration | Implemented; historical local runtime verification | `application.properties`; `Employee.java`; `Project.java`; historical `BUILD_TRACKER.md` |
| Employee create/list/read/update/delete | Implemented; historical unit/MVC/manual verification | `employee/controller/EmployeeController.java`, `employee/service/EmployeeService.java` |
| Project create/list/read/update/delete | Implemented; historical unit/MVC/manual verification | `project/controller/ProjectController.java`, `project/service/ProjectService.java` |
| Relationship mapping / join table | Implemented; historical manual lifecycle evidence | `Project.java` owns `employee_project`; `Employee.java` inverse side; screenshots in `evidence/` |
| Direct assignment/unassignment | Implemented; historically tested | `PUT/DELETE /api/projects/{projectId}/employees/{employeeId}` |
| Completion, capacity, and update guards | Implemented; historically unit/MVC tested | `ProjectService.assignEmployeeToProject`, `updateProject`; `AllocationConflictException` -> 409 |
| Pessimistic Project-row lock | Implemented; historical first-race verification | `ProjectRepository.findByIdForUpdate` annotated `PESSIMISTIC_WRITE`; transactional assignment/update/removal |
| Concurrency tests | **Source present; current execution unverified** | Two `@RepeatedTest(10)` methods in `ProjectConcurrencyIntegrationTest.java` |
| Multi-project draft/review/confirm workflow | **Designed only** | `ALLOCATION_API.md`; no allocation draft DTO/controller/session/confirmation service in repository |
| Assigned-member/assigned-project read APIs for UI | **Not implemented as dedicated endpoints** | Current employee/project response DTOs omit relationship summaries |
| Spring Security, authentication, authorization, CSRF | **Not implemented** | No security dependency, security configuration, account model, login/logout routes or authorization checks |
| React frontend, Docker packaging, CI, migrations, deployment | **Not implemented in supplied source** | No frontend source, Dockerfile, workflow, Flyway/Liquibase config, or deployment manifest |

## Observed REST endpoints (current, unauthenticated development baseline)

| Method | Path | Source |
|---|---|---|
| POST, GET | `/api/employees` | `EmployeeController` |
| GET, PUT, DELETE | `/api/employees/{id}` | `EmployeeController` |
| POST, GET | `/api/projects` | `ProjectController` |
| GET, PUT, DELETE | `/api/projects/{id}` | `ProjectController` |
| PUT, DELETE | `/api/projects/{projectId}/employees/{employeeId}` | `ProjectController` |

The `health` learning endpoints also exist. **No `/api/admin/allocations` routes are implemented.** These `/api/employees` and `/api/projects` endpoints are not secured by `ADMIN` authorization. The planned `/api/admin/...` routes in the design are future contracts, not currently callable APIs.

## Evidence ledger — do not conflate the columns

| Evidence | Type | Date | Outcome/status |
|---|---|---|---|
| Employee + Project CRUD Postman/local PostgreSQL | Owner-supplied manual evidence | 2026-11-06–07 | Historical passes recorded in pack v2.1 |
| Relationship unassignment and both parent-deletion directions | Owner-supplied Postman/DBeaver screenshots | 2026-11-07 | Historical passes with stated evidence limitations |
| 47-test full Maven suite | Owner-reported local terminal output | 2026-11-07 | Passed **before** concurrency integration test was added |
| Final-seat `ProjectConcurrencyIntegrationTest` | Owner-reported Docker/Postgres/Testcontainers log | 2026-11-10 | 1 integration test passed in the earlier snapshot |
| Two `@RepeatedTest(10)` methods | Static inspection of current uploaded Java code | 2026-11-19 | Source implemented; **no current execution result** |
| Full Maven suite with current source | Not provided/run here | 2026-11-19 | **Pending** |

## Risks and gaps for engineering follow-up

1. **Current tests not rerun:** Need a fresh full-suite report including both repeated concurrency scenarios. An expected test count is not a result.
2. **Documentation not present in source archive:** v2.1 docs were supplied separately. The team must store docs and code together in Git, preferably `/docs/project/`, with a single commit reference to prevent drift.
3. **Security gap:** Business endpoints are unauthenticated. Keep backend on localhost and avoid any public exposure until login/roles/CSRF are implemented and tested.
4. **Unimplemented core workflow:** No server-side allocation draft, review, confirm, lock-ordered multi-project transaction, or workflow-specific tests.
5. **Business-list/read gap:** No dedicated employee-project/project-employee summary API for the planned admin and employee UI.
6. **DB/deploy gap:** `spring.jpa.hibernate.ddl-auto=update`, SQL visibility and verbose Spring MVC logging are development settings. Adopt migrations, profile-specific config and safe logs before release.
7. **Additional race/error coverage:** Project deletion and employee deletion need more PostgreSQL-backed lifecycle/concurrency testing; this is a risk to investigate, **not a proven bug**. Also add invalid request-body and persistence boundary integration checks.
8. **No usable source SHA:** The archive is not a Git clone. Future evidence must name commit SHA, command, date, environment, and observed result.

## Recommended immediate sequence

**Gate A — Verify and stabilize this exact snapshot:**

- [ ] Commit current code and `docs/project/` in one Git revision; record SHA.
- [ ] On developer machine, verify `java -version`, `docker info`, and intended DB env variables (never print secrets).
- [ ] Run `./mvnw -Dtest=ProjectConcurrencyIntegrationTest test` and capture both repeated scenarios with exact totals/outcomes.
- [ ] Run `source .env.local && ./mvnw clean test` (or equivalent safe env setup) and capture exact aggregate test result + reports.
- [ ] Investigate failures before declaring M3.1 concurrency verified; update evidence and tracker only after results are observed.

**Gate B — Begin implementation, one vertical slice at a time:**

- [ ] First small coding increment: `AllocationDraftRequest` and focused request-validation tests (with `Long employeeId` and `List<Long> projectIds`), plus duplicate-ID validation at the service boundary.
- [ ] Draft session create/read/discard; no DB writes.
- [ ] Live review (read-only, non-reserving).
- [ ] Atomic multi-project confirmation with ordered Project locks and rollback tests.
- [ ] Manual Postman/PostgreSQL verification, documentation version bump, and commit.

Detailed acceptance tests and learning sequence are in `NEXT_MILESTONE_M3_1.md`. Do not change the previously agreed allocation rules in `ALLOCATION_API.md` without an explicit ADR/requirements update.

## Environment limitation of this audit

This audit inspected the uploaded ZIP contents. It did not run Maven, Docker, PostgreSQL or the project on the developer's computer. This audit environment has Java 21 but no `mvn` or `docker` executable; dependencies and a live database were not provided. Therefore **no current test is marked passed by this audit**.
