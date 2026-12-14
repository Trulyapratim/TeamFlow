# TeamFlow Documentation Pack

**Project:** TeamFlow — Employee & Project Allocation Management System  
**Documentation version:** 2.8  
**Status (2026-12-01):** M3.1 allocation source pushed at `8c91165`; owner-reported PostgreSQL integration **6/6** and full regression **101/101** green. Draft CRUD, live review, and atomic multi-project confirmation are implemented. **Route normalization to canonical `/api/admin/allocations` is the final code change to test before publishing v2.8 docs.** Spring Security, UI, and deployment remain pending.  
**Last updated:** 2026-12-01

This folder is the durable project record. It distinguishes intended product design from implemented and verified behavior so that project status does not get lost in chat history.

## Most recent state (2026-12-01, v2.8)

Read `CURRENT_STATE_2026-12-01.md` and `evidence/allocation-m3-1-completion-2026-12-01.md` first. They supersede the **dated historical status** sections below. The complete documentation history and every legacy evidence image have been retained. The v2.8 ZIP uses `docs/project/...` paths for safe extraction from the TeamFlow repository root.

## Documents

| File | Purpose | When to update |
|---|---|---|
| `CURRENT_STATE_2026-12-01.md` | **Current M3.1 completion, test provenance, and plural-route migration release gate** | After each milestone |
| `CURRENT_STATE_2026-11-30.md` | **Latest status: 75-test reference validation, local-commit provenance gap, next session draft** | After test/run evidence changes |
| `CURRENT_STATE_2026-11-20.md` | Historical M3.1 DTO-validation and 71-test checkpoint | Preserve as dated evidence |
| `CURRENT_STATE_2026-11-19.md` | Historical static source-vs-docs audit and evidence boundaries | Preserve for traceability |
| `NEXT_MILESTONE_M3_1.md` | Next actionable implementation plan, learning goals, and acceptance tests | After every step or milestone decision |
| `PROJECT_BRIEF.md` | Product description, scope, users, requirements, workflows, and business rules | When requirements or scope change |
| `TECHNICAL_DESIGN.md` | Stack, architecture, data model, endpoint design, security approach, and technical decisions | When a design decision is confirmed or changed |
| `EMPLOYEE_API.md` | Current Employee endpoint contract, request DTO constraints, cURL examples, and manual verification log | When Employee API behavior or tests change |
| `PROJECT_API.md` | Current Project endpoint contract, request DTO constraints, cURL examples, and manual/automated verification log | When Project API behavior or tests change |
| `ALLOCATION_API.md` | Allocation business rules, session-draft lifecycle, DTO baseline, API contract, transaction and concurrency policy | When allocation design or implementation changes |
| `FINAL_DOCUMENTATION_PLAN.md` | Checklist for the finished GitHub project documentation | As final artifacts are produced |
| `BUILD_TRACKER.md` | Current milestone, completed work, verification evidence, blockers, and next tasks | At the end of every work session or milestone |
| `CHANGELOG.md` | Version-by-version history of documentation changes | Whenever the documentation pack version changes |
| `AI_COLLABORATION_PROTOCOL.md` | Source-of-truth and collaboration rules | When the collaboration process changes |
| `M1_SETUP_GUIDE.md` | Initial local setup and environment notes | When setup instructions change |
| `evidence/allocation-m3-1-completion-2026-12-01.md` | Owner-provided 101/101 suite, 6/6 integration, and Git checkpoint evidence | After verification changes |
| `evidence/` | Owner-supplied Postman/DBeaver screenshots, terminal evidence and Git traceability notes | When new verification evidence is captured |

## Historical project status — 2026-11-30 (v2.7.1)

- **Latest verified-by-user test summaries:** 4/4 focused service tests and 75/75 full Maven executions; zero failures/errors/skips. No full success log attached; service commit `aa541ae` was confirmed from the owner's local terminal output.
- **New business logic:** `AllocationDraftService.validateReferences()` validates employee existence, then every project existence. No session storage or persisted bulk assignments yet.
- **Docs v2.6 Git sync complete:** documentation commit `432ae81`, following DTO code commit `854787e`.
- **Next:** commit updated documentation and push local service commit `aa541ae`; implement session-backed draft POST first, with controller tests and explicit 404 handling; then GET review, DELETE discard and atomic confirmation.
- **Security boundary:** `/api/admin/allocations` is not yet protected by an ADMIN policy. Local-development-only until security is implemented.

## Historical project status — 2026-11-20 verification checkpoint

> **v2.6 latest status:** owner-provided focused 4/4 passed; first 71-test full run hit a Docker environment error; latest owner-reported rerun is 71/71 with no failures/errors/skips. See `evidence/allocation-draft-validation-71-tests-2026-11-20.md`. The historical 69-test and 67-test statements below describe earlier checkpoints, not the latest run. The code commit `854787e` is recorded; `docs/project/` still needs to be populated and committed.

See **`CURRENT_STATE_2026-11-30.md`** for the latest verification checkpoint, and **`CURRENT_STATE_2026-11-19.md`** for the previous static audit, and **`NEXT_MILESTONE_M3_1.md`** for the next actions. The prior owner-reported runtime/test observations remain recorded in `BUILD_TRACKER.md` and `evidence/`.

- **Source-implemented:** Employee CRUD; Project CRUD; owning/inverse JPA relationship mapping; direct PUT/DELETE association routes; completed/full project rejection; maximum-capacity update safeguard; HTTP 409 conflict mapping; pessimistic row locking in project assignment, update and removal.
- **Latest test results:** Owner reported 71/71 full Maven regression tests and 4/4 focused allocation DTO tests, with 0 failures/errors/skips. Earlier checkpoints were 69/69 and 67/67 full suites, and 20/20 focused PostgreSQL concurrency tests. See `evidence/allocation-draft-validation-71-tests-2026-11-20.md` and `evidence/postgresql-concurrency-full-suite-2026-11-20.md`.
- **Historically recorded:** 47 passing tests on 2026-11-07; one Testcontainers-backed final-seat test on 2026-11-10. Both are superseded by the newer 2026-11-20 suite for present testing status.
- **New committed increment:** Request record, custom unique-project-ID annotation, constraint validator and JUnit tests committed as `854787e`; revised final four-test source has not been re-reviewed individually.
- **Designed, not built:** session-backed multi-project draft, live review, and atomic confirmation workflow.
- **Unimplemented:** Spring Security, React client, assignment-summary read APIs, Docker deployment packaging, production migrations and CI.
- **Source-control gap:** Pre-DTO baseline `7d553f9`; current DTO-validation code commit `854787e` with clean tree reported. `git add docs/project` failed because that path did not exist; sync this pack under `docs/project/` and create a **separate documentation commit**.

## How to use this pack

1. Keep this folder in the TeamFlow Git repository, ideally under `/docs/project/` during development.
2. Before implementing a milestone, read the relevant requirements and design decisions.
3. After implementation, update `BUILD_TRACKER.md` with what actually changed and how it was verified.
4. Update `TECHNICAL_DESIGN.md` when a design decision is confirmed, not merely discussed.
5. Update feature-specific references such as `EMPLOYEE_API.md` when endpoints or test results change.
6. After each significant milestone, synchronize every affected document, update the documentation-pack version/changelog, and produce a refreshed ZIP for the project owner.
7. Never mark work verified because code was drafted in chat; record only local results that were actually observed.
8. If code and documentation disagree, inspect the repository and resolve the mismatch rather than silently treating either as correct.

## Status vocabulary

- **Not started** — no implementation work has begun.
- **In progress** — work has begun but acceptance checks are incomplete.
- **Blocked** — progress depends on an unresolved issue or decision.
- **Implemented** — code exists, but verification may still be incomplete.
- **Verified** — stated acceptance checks have passed and evidence is recorded.
- **Deferred** — intentionally postponed, with a reason recorded.


## Historical verification — 2026-11-10 (superseded as current-state source by the 2026-11-19 audit)

The project owner ran `./mvnw -Dtest=ProjectConcurrencyIntegrationTest test`: 1 test passed, 0 failures, 0 errors, 0 skipped. Testcontainers 2.0.5 started `postgres:18-alpine`; Hibernate reported PostgreSQL 18.6 and the isolated database `teamflow_test`. The tested single-project final-seat race produced one assignment success, one service-level allocation conflict, and a final join-table count of five. See `evidence/postgresql-concurrency-integration-2026-11-10.md`. The 47-test result is historical; the new aggregate 67/67 result is recorded in `evidence/postgresql-concurrency-full-suite-2026-11-20.md`.

[Current backend milestones and verification](BACKEND_MILESTONES.md) supersede historical status notes.
