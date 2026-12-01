# TeamFlow — M3.1 Next Build Plan (historical learning-first plan)

> **2026-12-01 — M3.1 implementation handoff:** The step-by-step plan below is preserved as **historical learning guidance**. The core workflow (session drafts, live eligibility review and atomic confirmation) has been implemented and pushed as `8c91165`; owner reported 101/101 full and 6/6 PostgreSQL integration tests green. **Remaining finalization:** normalize `/api/admin/allocation` to canonical plural `/api/admin/allocations`, run tests, install v2.8 docs, create PR. **Next feature milestone:** Spring Security authentication and ADMIN-only authorization. See `CURRENT_STATE_2026-12-01.md`.


**Created:** 2026-11-19  
**Status (2026-11-30, v2.7.1):** Step 0 PostgreSQL test gate passed. Step 1 DTO and repository-reference validation implemented: owner-reported 4/4 focused service tests and 75/75 full regressions green. Known local commits: DTO `854787e`, docs v2.6 `432ae81`, service reference checks `aa541ae`. Latest service commit has not yet been verified on GitHub; publication and documentation commit are still pending. **Next milestone:** Step 2, session-backed draft lifecycle. Steps 3 and 4, live review and atomic multi-project confirmation, remain pending.\
**Requirements baseline:** `PROJECT_BRIEF.md`, §6.3 and §7; endpoint/DTO contract: `ALLOCATION_API.md`.

## Why this is our next milestone

Employee CRUD, Project CRUD, and direct relationship mutation already establish the backend foundation. The core product differentiator still missing is: **an administrator selects one employee and several projects; the server saves a draft, shows current capacity, and atomically confirms every assignment or none.** This teaches HTTP sessions, Bean Validation, JPA mapping, transactions, pessimistic locking, and tests using a real PostgreSQL instance. A frontend is more valuable once that backend contract is reliable.

## Step 0 — Current tests and documentation alignment (test gate passed; Git traceability pending)

**Learning goals:** JUnit 5 `@RepeatedTest`, Maven Surefire, Testcontainers and PostgreSQL concurrency.  
**Files already present:** `ProjectConcurrencyIntegrationTest.java`, `AbstractPostgresIntegrationTest.java`, `ProjectService.java`.

Acceptance gate:
- [ ] Source+docs committed together; write the **post-DTO** SHA in tracker (old clean baseline is `7d553f921ad9014f5dbc353e7cb4c020649e5be4`).
- [x] Focused concurrency test run on Docker-backed PostgreSQL: 20 tests passed (2026-11-20).
- [x] Complete `./mvnw clean test` result collected: 67 tests passed, no failures/errors/skips; environment/date recorded. **Commit SHA still pending separately.**
- [x] Initial Docker-not-running blocker resolved; successful evidence stored at `evidence/postgresql-concurrency-full-suite-2026-11-20.md`.

Commands for a prepared developer workstation:

```bash
java -version
docker info
./mvnw -Dtest=ProjectConcurrencyIntegrationTest test
source .env.local && ./mvnw clean test
```

`source .env.local` is for the documented local macOS setup only; do not share that file or its secret contents. Docker and the local application PostgreSQL environment may be required by different tests. The initial **67** estimate (47 plain tests + two methods repeated 10 times) is now corroborated by the owner-supplied 2026-11-20 clean Maven output: **67/67 passed**. The terminal run still needs linkage to a specific Git commit.

## Step 1 — Allocation draft input validation (4/4 focused; 71/71 full green; final revised test code/commit pending)

**Concepts to learn immediately:** Java record DTO, `@Valid`, `@NotNull`, `@Positive`, `@NotEmpty`, nested container element validation, difference between syntactic validation and business validation, why a `List` (not `Set`) is needed for duplicate detection.

**Owner-reported code increment (actual diff still needs review):**

- `com.teamflow.allocation.dto.AllocationDraftRequest` record with `Long employeeId`, `List<Long> projectIds`, built-in field/element constraints, and `@UniqueProjectIds`.
- `com.teamflow.allocation.validation.UniqueProjectIds` custom Jakarta validation annotation and `UniqueProjectIdsValidator` based on comparing list size with `HashSet` size.
- `AllocationDraftRequestTest`: initial structural test + duplicate-ID test. Expected RED assertion failure (2 runs, 1 failure, 0 errors) followed by 2/2 focused pass and 69/69 full regression pass (owner-reported).

**Still to verify or implement:** Review the *revised* four-method test source (the earlier DTO/validator/source and two-method test were reviewed from pasted text); confirm null boundaries and precise violation assertions; commit code+docs. Entity existence checks and 400/404 HTTP endpoint semantics remain unimplemented because no draft controller/session endpoint has been added. Avoid making draft session mutations until validation is correct.

**Definition of done for full Step 1:** request shape and duplicate validation source reviewed; invalid request values rejected; employee/project presence checked in service before state replacement; tests cover missing IDs; 400/404 contract tested once controller wiring exists.

## Step 1 completion update — 2026-11-30

**Implemented / owner-reported GREEN:** Four DTO tests and four `AllocationDraftServiceTest` methods; latest full Maven suite reported 75/75 green. Service checks employee existence and each project existence without persisting assignments. Latest local service commit is `aa541ae`, confirmed by the owner's `git log -3 --oneline`; remote push is pending verification. This closes the *reference-validation coding increment*, **not** the complete Step 1 HTTP contract (400/404 controller tests still pending). Historical to-dos above refer to earlier states.

**First Step 2 RED test:** Use a Spring MVC `MockMvc` test to verify that `POST /api/admin/allocations/draft` accepts a valid `AllocationDraftRequest`, validates references, stores a minimal immutable ID draft in `HttpSession` under `TEAMFLOW_ALLOCATION_DRAFT`, returns `200` with `AllocationDraftResponse`, and does not write to the join table. Implement session replacement only after validation succeeds; follow with cross-session isolation and discard tests. `NoSuchElementException` is not currently mapped to 404 by the published `GlobalExceptionHandler`; resolve and test HTTP mapping as part of the controller work.

## Step 2 — Session-backed draft lifecycle, with no DB writes

**Learning goals:** `HttpSession` lifecycle and separation of per-session temporary state from committed database state. Draft is IDs only; do not store JPA entities.

**Proposed REST contract** (already accepted in `ALLOCATION_API.md`):

- `POST /api/admin/allocations/draft`: save/replace a validated draft; 200.
- `GET /api/admin/allocations/draft`: eventually return live review; 404 if no draft.
- `DELETE /api/admin/allocations/draft`: discard draft; 204 whether or not one exists.

**Definition of done:** A valid draft is scoped to one session; no `employee_project` rows are added; invalid draft cannot overwrite previous valid state; missing draft returns documented status; discard is idempotent; tests show separate sessions do not share draft data.

**Temporary security boundary:** These are target `ADMIN` routes but Spring Security is not present. Use local-development-only testing and document that the APIs are not production-secure. Implement and test real authorization before exposing these routes publicly.

## Step 3 — Live, read-only review

**Learning goals:** deriving a DTO from entity/repository state, read-only operations, capacity checks, stale snapshots.

Acceptance checks:
- [ ] Review reports employee and each project, status, assigned team count, max team size, remaining slots and already-assigned flag.
- [ ] One completed, full or already-assigned project produces a blocking reason and `canConfirm=false`.
- [ ] Review performs **zero** writes and reserves **zero** capacity.
- [ ] Changing DB state after drafting changes the next review result; retaining the draft remains safe.

## Step 4 — Transactional all-or-nothing confirmation

**Learning goals:** `@Transactional`, rollback, JPA owning side, pessimistic write locks, lock ordering, TOCTOU race conditions, after-commit session cleanup.

Acceptance checks:
- [ ] `POST /api/admin/allocations/confirm` returns 404 with no draft.
- [ ] In one transaction, re-fetch employee and lock selected Project rows in ascending ID order **before** validation or relationship writes.
- [ ] A completed/full project, duplicate association or missing record prevents **every** insert in the request; return documented conflict/not-found status.
- [ ] Successful confirmation inserts all requested distinct links and returns documented response; only then is the draft cleared.
- [ ] Failed transaction preserves the draft.
- [ ] PostgreSQL-backed tests prove multi-project rollback and competing final-seat confirmation behavior.
- [ ] Existing direct project assignment/update locking rules remain consistent.

## Step 5 — Verification, review, docs, commit

- [ ] Focused unit/MVC tests pass; PostgreSQL integration tests pass.
- [ ] Postman requests and SQL query show draft is not committed before confirm, all relationships are added on success, and nothing is added on failure.
- [ ] Capture test output, commit SHA, DB engine/version and date under `evidence/`; exclude credentials and private data.
- [ ] Update `BUILD_TRACKER.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, `README.md` and `CHANGELOG.md` as appropriate, increment pack version and commit code+docs together.

## After M3.1, not before

Next planned milestones are Spring Security/session authentication and `ADMIN`/`EMPLOYEE` authorization; relationship-read APIs for employee/admin views; React/Vite frontend; backend/frontend integration tests; migrations, Docker, CI, and public deployment. The **order after M3.1** can be refined through an ADR; none are implemented in this source snapshot.

## Mentoring protocol for each small increment

1. Explain what problem the increment solves and which Java/Spring concepts are missing.
2. Propose a minimal design against the existing package structure.
3. Have the project owner implement the smallest change and share the diff/updated source.
4. Review the code, ask for focused test output, investigate failures, and evaluate edge cases.
5. Mark **implemented** only when code is inspected, **verified** only when a result is observed, and capture evidence before updating documents.
6. End with one next task and a new versioned documentation pack after significant progress.
