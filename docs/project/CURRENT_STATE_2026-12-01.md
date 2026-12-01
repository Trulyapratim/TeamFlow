# TeamFlow — Current State (2026-12-01, documentation v2.8)

**Scope:** M3.1 — session-backed multi-project allocation, live review, confirmation, PostgreSQL verification.  
**Observed branch:** `feat/allocation-draft-validation` synchronized at commit `8c91165` (`git status -sb` was clean).  
**Prior commits:** `e14004c` session-backed draft lifecycle; `869db4f` documentation reference-validation checkpoint.  
**Verification provenance:** test counts and local git status were supplied by the project owner. The published GitHub branch's controller and existing v2.7.1 documentation were inspected. No new tests were run by the documentation author.

## Current implementation, tested by the owner

- Request DTO with Jakarta Validation and custom unique project-ID constraint; employee/project reference validation before draft replacement.
- `POST /draft` stores immutable ID-only state under session key `TEAMFLOW_ALLOCATION_DRAFT`; `GET /draft` returns that state; `DELETE /draft` clears it idempotently. Drafts in separate HTTP sessions are isolated.
- `GET /draft/review` computes read-only live review: employee summary; per-project name, status, assigned count, capacity remaining, existing pair, eligibility, blockers; aggregate `canConfirm`.
- `POST /confirm` calls transactional `AllocationDraftService.confirmDraft()`, then removes the session draft **only after** successful service return. Failed confirmation preserves draft.
- Confirmation re-fetches employee, sorts project IDs ascending, obtains `ProjectRepository.findByIdForUpdate()` pessimistic project-row locks, validates every selected project before changing ownership-side `Project.employees`, and persists links together on JPA transaction commit.
- `GlobalExceptionHandler` maps missing employee/project to HTTP 404 and allocation conflicts to HTTP 409. Business-rule checks reject completed projects, already-assigned pairs, and full projects.

## Local test evidence reported 2026-12-01

| Test checkpoint | Execution result | Caveat |
|---|---|---|
| `AllocationDraftControllerTest` | 14/14 passed | Mocked service; session and status/serialization behavior |
| `AllocationReviewServiceTest` | 4/4 passed | Mockito-only live eligibility logic |
| Confirmation service unit tests | 2/2 passed | Locally named `AllocationConfirmationResponseTest.java` in staged Git status |
| `AllocationConfirmationIntegrationTest` (initial) | 5/5 passed | PostgreSQL Testcontainers; persistence, validation block, 3 concurrency runs |
| `AllocationConfirmationIntegrationTest` (with rollback) | 6/6 passed | Additional database constraint forces write failure; both join-table counts remain zero |
| Full `./mvnw clean test` | **101/101 passed** | User-supplied Maven summary, zero failures/errors/skips |

The integration tests reuse `AbstractPostgresIntegrationTest` and a Docker PostgreSQL container (`postgres:18-alpine` in source inspection), instead of defining a second container configuration. They establish the tested database behavior, not exhaustive security or production-load guarantees. Full test output was not supplied as a standalone log artifact.

## API route alignment required before final v2.8 documentation commit

**Source at `8c91165` still uses** `@RequestMapping("/api/admin/allocation")` (singular). **Canonical contract** in this pack is `/api/admin/allocations` (plural), with these paths:

| Verb | Canonical endpoint | Response |
|---|---|---|
| POST | `/api/admin/allocations/draft` | Stores IDs, returns `AllocationDraftResponse` (200) |
| GET | `/api/admin/allocations/draft` | Returns stored IDs (200) or 404 |
| GET | `/api/admin/allocations/draft/review` | Returns live `AllocationReviewResponse` (200) or 404 |
| DELETE | `/api/admin/allocations/draft` | Removes session draft (204) |
| POST | `/api/admin/allocations/confirm` | Transactional assignment summary (200) or error |

**Release gate:** Update the controller mapping and all corresponding tests in the same code commit, run focused controller tests and `./mvnw clean test`, and only then apply and commit the v2.8 documentation ZIP. The passing 101/101 result is **pre-route-rename**, not a claim that plural URLs were already tested.

## Deferred / next milestone

- Spring Security authentication and ADMIN-only authorization are **not implemented**. The admin-looking routes remain local-development-only until secured.
- UI, deployment packaging, production schema migrations, audit logging and integration of frontend are separate milestones.
- Test class `AllocationConfirmationResponseTest` contains service confirmation behavior; consider renaming to `AllocationConfirmationServiceTest` for clarity when convenient (not a release blocker).
- Historical `CURRENT_STATE_*`, `NEXT_MILESTONE_M3_1.md`, prior test checkpoint notes, and all DBeaver/Postman evidence images are intentionally preserved.

## Immediate handoff

1. Normalize singular route to plural in the controller and `AllocationDraftControllerTest`, and search remaining source references.
2. Run focused controller tests and full regression (Docker running). Fix any regressions before merging.
3. Unzip v2.8 at repo root, review `docs/project/` changes, commit and push documentation.
4. Open PR from `feat/allocation-draft-validation` to `main`; review changes and CI. Then move to the Spring Security milestone.
