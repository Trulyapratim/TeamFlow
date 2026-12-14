# TeamFlow — Allocation API and Business Rules

> **Current through M5.3 (v3.4).** See [verified backend contracts](BACKEND_MILESTONES.md). Older status and route proposals below are historical. Management uses /api/employees and /api/projects, allocation uses /api/admin/allocations, and self-service uses /api/employee. React integration remains M6.

**API contract version:** 0.4 — M3.1 completed; canonical route alignment pending local verification  
**Prepared:** 2026-11-07; audited against source 2026-11-19  
**Milestone:** M3.1 — Allocation business logic and API boundaries  
**Current checkpoint (2026-12-01, v2.8):** Session draft, live review and atomic confirmation are implemented on the feature branch at `8c91165`; owner-reported 6/6 PostgreSQL integration and 101/101 full suite pass. **Code currently uses singular `/api/admin/allocation`**; update controller/tests to plural `/api/admin/allocations` and rerun before final docs commit. The November status updates below are preserved as dated history.  
**Status as of 2026-11-19 audit:** Session-backed multi-project draft/review/confirmation remains unimplemented. Direct single-project safeguards exist. The newer source includes **two** concurrency scenarios, each `@RepeatedTest(10)`; their new execution status is unknown. The historical 2026-11-10 evidence covers only one earlier single-run final-seat scenario. See `CURRENT_STATE_2026-11-19.md`.

> **Earlier verification update (2026-11-20, v2.3):** Owner-supplied terminal output confirms 20/20 PostgreSQL concurrency test executions and 67/67 clean Maven executions passed (0 failures, 0 errors, 0 skipped). See `evidence/postgresql-concurrency-full-suite-2026-11-20.md`. Earlier test-pending notes below are historical snapshots. The session-based bulk allocation workflow is still only designed, not implemented. Tested working-tree Git SHA is unknown.

> **M3.1 latest validation checkpoint (2026-11-20, v2.5):** Owner pasted the DTO, custom validator and initial tests for review. A new focused 4-test run passed, and the owner later reported a successful full 71-test regression suite after resolving a Docker environment blocker. Final revised four-test source and the new Git SHA still need to be captured. Request validation does not imply allocation API routes, session draft state or multi-project confirmation are implemented. See `evidence/allocation-draft-validation-71-tests-2026-11-20.md`.

> **M3.1 DTO progress (2026-11-20, v2.4):** The owner reports adding a `AllocationDraftRequest` record, custom `@UniqueProjectIds` constraint/validator, and two JUnit test methods. The deliberate duplicate-ID RED test failed by assertion, then the focused suite passed 2/2 and the full suite passed 69/69 (0 failures/errors/skips). The actual post-change Java source/diff and new Git SHA have not yet been supplied, so this is owner-reported implementation pending review. No allocation endpoint, session draft, entity-existence check, live review or confirmation has been verified. See `evidence/allocation-draft-validation-full-suite-2026-11-20.md`.

> **Current implementation status (2026-11-30, documentation v2.7.1):** The project owner reports implementing `AllocationDraftService.validateReferences()` with employee-first and per-project `existsById()` checks and `NoSuchElementException` for missing records. **4/4 focused service tests and 75/75 full Maven tests were reported passing.** The owner reports committing this local increment; its local SHA is `aa541ae` per the owner's `git log` output, while the published feature branch was last seen at docs commit `432ae81` (push pending verification). The request DTO and custom duplicate constraint were previously committed as `854787e`. This **does not** mean the `POST`, `GET`, `DELETE` or confirm routes, session state, live review, HTTP 404 mapping, or atomic bulk writes exist. The accepted API contract below is unchanged. Earlier dated status notes remain historical.

## 1. Scope and design boundary

The first allocation workflow assigns **one existing employee to one or more existing projects** in a single administrator action. It is an additive assignment workflow: it creates Employee–Project links; it does not edit employee details, project details, or remove existing assignments.

The current database model remains the direct `Project`–`Employee` many-to-many relationship through `employee_project`. Do not introduce a separate `Allocation` entity for this increment: the current requirement has no allocation-specific attributes such as allocation percentage, assigned role, hours, approval state, or audit history.

This workflow is distinct from the already implemented direct single-link endpoints:

- `PUT /api/projects/{projectId}/employees/{employeeId}`
- `DELETE /api/projects/{projectId}/employees/{employeeId}`

The new workflow adds a session-backed draft, live review, and atomic multi-project confirmation. Direct association endpoints remain a local-development baseline until authorization is added.

## 2. Business rules

1. A draft contains exactly one `employeeId` and at least one `projectId`.
2. The employee and every selected project must exist when a draft is created. They must be fetched again during review and confirmation because records can change after draft creation.
3. `projectIds` must contain positive IDs and no duplicate IDs. Reject duplicates; do not silently deduplicate them.
4. One employee may belong to multiple different projects.
5. A selected employee/project pair must not already exist. An existing pair blocks confirmation; do not silently skip it.
6. `PLANNED` and `ACTIVE` projects may receive new allocations. `COMPLETED` projects may not.
7. For every selected project, the current assigned employee count plus this one proposed employee must be less than or equal to `maxTeamSize`.
8. The review response is informational. Confirmation must reload and revalidate all state using the database transaction that writes the associations.
9. A multi-project confirmation is all-or-nothing. Validate every selected project before writing any association; any later database failure must roll back the whole transaction.
10. A failed confirmation retains the session draft so the administrator can correct or discard it.
11. A successful confirmation clears the draft only after the transactional service has committed successfully.
12. Deleting an employee or project continues to remove only relevant join-table links, preserving the other parent records (manual lifecycle behavior recorded in v1.8).
13. Allocation management is an administrator-only capability in the target product. The current application does not yet have Spring Security; these routes must remain local-development-only until ADMIN authorization is enforced.

There is no employee-wide workload limit, allocation percentage, role-on-project, date range, or cross-project scheduling rule in the current requirements. Do not invent such limits in this increment.

## 3. Draft lifecycle and session semantics

- Store one current draft per server-side HTTP session.
- Store only IDs and minimal immutable request state, not JPA entities or Hibernate proxies.
- A valid new draft replaces the previous draft for that same session.
- Validate the request shape, duplicate project IDs, and referenced record existence before replacing the current draft. An invalid draft request must not overwrite a previously valid draft.
- Re-fetch the employee and projects from repositories when building the review response and again when confirming.
- Clear the draft after successful confirmation and when the authenticated session is invalidated/logged out.
- Keep the draft if review detects a business-rule blocker or confirmation fails.
- If the session has no draft (including a new/expired session), the read and confirm endpoints return `404 Not Found` with a stable allocation-draft error message. Discarding an absent draft remains idempotent and returns `204 No Content`.

Suggested session attribute key: `TEAMFLOW_ALLOCATION_DRAFT`. Treat the value as an internal implementation detail, not a client-controlled identifier.

## 4. API contract

The `/api/admin/allocations` prefix is the canonical route namespace; source commit `8c91165` still uses singular `/api/admin/allocation` and requires a controller/test rename before this documentation can be treated as aligned. Because Spring Security and ADMIN authorization are not implemented yet, these routes are not production-secure until the security milestone is complete.

### 4.1 Create or replace the current draft

`POST /api/admin/allocations/draft`  
Success: `200 OK`

Request:

```json
{
  "employeeId": 9,
  "projectIds": [3, 5, 8]
}
```

Validation:

- `employeeId`: required, positive integer.
- `projectIds`: required, non-empty array of positive integers.
- Duplicate project IDs: `400 Bad Request`.
- Missing employee or any missing selected project: `404 Not Found`.

The endpoint stores only the IDs in the current session and returns an `AllocationDraftResponse` with the stored IDs. It does not write to `employee_project`.

### 4.2 Read the saved ID-only draft

`GET /api/admin/allocations/draft`  
Success: `200 OK` with `AllocationDraftResponse` (`employeeId`, `projectIds`); no draft: `404 Not Found`.

This route retrieves only session-stored IDs. It does **not** perform live capacity review or return `canConfirm`.

### 4.3 Read the live allocation review

`GET /api/admin/allocations/draft/review`  
Success: `200 OK` with `AllocationReviewResponse`; no draft: `404 Not Found`.

The response includes:

- employee summary (`employeeId`, `name`);
- for each selected project: `projectId`, `projectName`, `status`, `currentTeamSize`, `maxTeamSize`, `remainingCapacity`, `alreadyAssigned`, `eligible`, and `blockingReasons`;
- top-level `canConfirm` and `blockingReasons`.

`remainingCapacity` is calculated as `maxTeamSize - currentTeamSize`; a negative value exposes a pre-existing over-capacity state rather than hiding it. `eligible` is true only if the project exists, is not `COMPLETED`, the employee is not already assigned, and at least one slot remains. `canConfirm` is true only when the employee exists and every selected project is eligible.

Review performs no writes. It is a snapshot only; it does not reserve capacity.

### 4.4 Confirm the current draft

`POST /api/admin/allocations/confirm`  
Request body: none; the server reads the current session draft.  
Success: `200 OK` with an `AllocationConfirmationResponse`.

On confirmation the service must:

1. Require a current draft.
2. Begin one database transaction.
3. Re-fetch the employee and lock all selected project rows for update, in ascending project-ID order.
4. Confirm that every requested project was found.
5. Re-check current project status, current assigned employee counts, and existing employee/project pairs.
6. Reject any `COMPLETED` project, existing pair, or project for which the proposed employee would exceed `maxTeamSize`.
7. Only after every selected project passes validation, add the employee to each selected project's owning-side `employees` collection.
8. Commit all relationship inserts together.
9. After the transactional service call returns successfully (therefore after commit), clear the session draft and return the result.

If validation or persistence fails, roll back all writes and retain the draft. Do not clear the session attribute from inside the transactional method before commit.

### 4.5 Discard the current draft

`DELETE /api/admin/allocations/draft`  
Success: `204 No Content`, whether or not a draft currently exists. Remove only the session draft; do not modify database assignments.

## 5. DTO baseline

Use records and Bean Validation where supported by the current project dependencies. Exact package names must follow the repository's existing conventions.

### `AllocationDraftRequest`

- `Long employeeId` — `@NotNull` and `@Positive`.
- `List<Long> projectIds` — `@NotEmpty`, with each element `@NotNull` and `@Positive`.
- Duplicate detection is proposed/owner-reported as a custom Jakarta `@UniqueProjectIds` field-level constraint (`ConstraintValidator<UniqueProjectIds, List<Long>>`). Keep `List` so duplicates can be detected and rejected, not silently removed. The service must separately verify employee and project existence before replacing session state.

### `AllocationDraftResponse`

- `Long employeeId`
- `List<Long> projectIds`

### `AllocationReviewResponse`

- `EmployeeSummary employee`
- `List<ProjectAllocationReview> projects`
- `boolean canConfirm`
- `List<String> blockingReasons`

`EmployeeSummary`: `Long employeeId`, `String name`.

`ProjectAllocationReview`: `Long projectId`, `String projectName`, `ProjectStatus status`, `int currentTeamSize`, `int maxTeamSize`, `int remainingCapacity`, `boolean alreadyAssigned`, `boolean eligible`, `List<String> blockingReasons`.

### `AllocationConfirmationResponse`

- `Long employeeId`
- `String employeeName`
- `List<AssignedProjectSummary> assignedProjects`
- `int assignedCount`

`AssignedProjectSummary`: `Long projectId`, `String projectName`.

Do not return JPA entities directly from allocation controllers.

## 6. Error/status contract

| Condition | HTTP status | Notes |
|---|---:|---|
| Invalid body, missing values, empty project list, duplicate project IDs | `400` | Request validation error |
| Employee missing, one or more selected projects missing, or no current draft for read/confirm | `404` | Nothing can be allocated from the requested state |
| Project is `COMPLETED` | `409` | Business-state conflict |
| Employee is already assigned to a selected project | `409` | Duplicate allocation conflict |
| One or more projects would exceed `maxTeamSize` | `409` | Capacity conflict |
| Draft created/replaced | `200` | Returns stored IDs; no DB assignment yet |
| Review retrieved | `200` | Snapshot only; no capacity reservation |
| Confirmation succeeds | `200` | Returns committed assignment summary |
| Draft discarded | `204` | Idempotent |

Use the existing `ApiErrorResponse` conventions if suitable, but include a stable machine-readable error code for allocation conflicts if the current response model can support it without breaking existing APIs. Confirm the actual exception-handler structure before implementing this enhancement.

## 7. Transaction and concurrency strategy

A transaction provides atomicity but does not by itself prevent two concurrent requests from both observing one remaining slot. The baseline strategy is pessimistic row locking:

- Add/confirm a repository query that loads selected `Project` rows with `PESSIMISTIC_WRITE`, ordered by project ID.
- Acquire every selected project lock before counting team members or validating status/capacity.
- Use a stable ascending lock order to reduce deadlock risk when two requests include overlapping project sets.
- Keep validation and relationship changes inside the same `@Transactional` service call.
- The Project update path that changes `status` or `maxTeamSize` must follow the same project-row locking discipline; otherwise an update could race with an allocation confirmation. Review and implement this interaction before declaring capacity protection complete.
- Keep the join-table unique constraint as a database backstop for duplicate pairs.

Add automated tests for: one available slot, full project, completed project, existing assignment, duplicate input ID, missing employee/project, all-or-nothing multi-project failure, and concurrent confirmations competing for the last slot. Concurrency coverage should use PostgreSQL-backed tests rather than repository mocks alone.


### Current code checkpoint — direct single-project safeguards (2026-11-07)

The broader session-backed allocation workflow in this document remains unimplemented. However, the existing direct Project assignment/update/removal service paths have begun enforcing the shared rules:

- New direct assignments to `COMPLETED` projects are rejected.
- New direct assignments are rejected when the project is at `maxTeamSize`.
- Repeating an existing pair remains idempotent.
- Project capacity cannot be reduced below the current assigned team size; equality is permitted.
- The direct assignment, Project update, and association-removal paths use a transactional `findByIdForUpdate()` repository lookup annotated with `PESSIMISTIC_WRITE`.
- `AllocationConflictException` is mapped to HTTP 409 for the direct API business-rule conflicts.

The owner reported `ProjectServiceTest` 17/17, `ProjectControllerTest` 13/13, and the complete Maven suite 47/47 before the new integration test was added. A PostgreSQL-backed integration test subsequently passed for two concurrent direct service assignments competing for the final seat in one project. This verifies that specific scenario, not every possible transaction schedule. For multi-project confirmation, lock all selected Project rows in ascending ID order before validating or writing any association. The full Maven suite must be rerun to refresh the aggregate count after the integration test addition.

## 8. Implementation sequence

1. Inspect the current source files, package layout, project helper methods, repository conventions, and existing test setup.
2. Add request/response DTOs and draft validation.
3. Add session-backed draft create/read/discard endpoints.
4. Add live review calculations.
5. Add the transactional, pessimistically locked confirmation service.
6. Add service/controller tests and PostgreSQL-backed integration tests.
7. Verify manually with Postman and DBeaver; capture evidence and update the tracker/API docs.

The session-backed draft/review/confirmation workflow and its DTO/controller/service implementation have not been claimed as implemented. Direct single-project status/capacity safeguards and a pessimistic-lock lookup are implemented in the existing Project service path. A PostgreSQL-backed final-seat concurrency test for that direct path passed on 2026-11-10; multi-project confirmation concurrency and atomicity are still unimplemented and unverified.


## 9. PostgreSQL concurrency verification checkpoint — 2026-11-10

The first database-backed concurrency test for the existing direct single-project assignment path has passed. This is a verification increment; it does not mean the session-backed allocation workflow described above has been implemented.

- Test class: `com.teamflow.project.integration.ProjectConcurrencyIntegrationTest`.
- Test method: `concurrentAssignments_shouldNotExceedProjectCapacity`.
- Infrastructure: Testcontainers 2.0.5, Docker Engine 29.4.3, `postgres:18-alpine`; Hibernate reported PostgreSQL 18.6.
- Database: isolated `teamflow_test`, configured dynamically from the container; the local development database was not used by this test.
- Scenario: create one Project with `maxTeamSize = 5`, assign four Employees, then release two worker threads to compete for the final seat through the real `ProjectService`.
- Assertions: exactly one result is `ASSIGNED`; exactly one is `CONFLICT` (the service raised `AllocationConflictException`); a direct SQL count of the Project's `employee_project` rows is exactly five.
- Runtime SQL evidence: Hibernate generated a PostgreSQL locking lookup using `FOR NO KEY UPDATE` for the Project row, corresponding to the configured pessimistic write lock.
- Result supplied by the project owner: 1 test, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS`.

**Verification boundary:** This is a PostgreSQL-backed, service-level integration test of the single-project final-seat race. The test calls `ProjectService` directly; it does not itself assert an HTTP response. The separate controller suite verifies the `AllocationConflictException` → HTTP 409 mapping. This test does not cover simultaneous Project capacity/status updates versus assignment, all possible concurrent schedules, multi-project ordered locking, or all-or-nothing bulk confirmation. The session-backed draft/review/confirmation workflow remains unimplemented. The full Maven suite has not yet been rerun after this new test was added; the last reported full-suite count of 47 predates it.

## 10. Current-source reconciliation — 2026-11-19

The uploaded source's `ProjectConcurrencyIntegrationTest` defines `concurrentAssignments_shouldNotExceedProjectCapacity` and `concurrentCapacityUpdateAndAssignment_shouldPreserveCapacity`, each annotated `@RepeatedTest(10)`. This is **test code present**, not verified passing test output for the current archive. The 2026-11-10 checkpoint above remains accurate for that earlier run, but the prior text that capacity-update-versus-assignment *test source* was missing is outdated. Keep the distinction between **coverage exists** and **coverage has passed** until the focused and full suites are executed and logs retained. No `/api/admin/allocations` workflow code exists. Follow `NEXT_MILESTONE_M3_1.md`.
