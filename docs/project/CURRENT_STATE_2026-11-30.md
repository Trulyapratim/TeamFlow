# TeamFlow — Current State (M3.1 reference-validation checkpoint)

**Checkpoint:** 2026-11-30 (Asia/Kolkata)\
**Documentation pack:** v2.7.1\
**Milestone:** M3.1 is **in progress**: DTO validation and repository-reference validation implemented/reported green. Session-backed draft, live review and atomic confirmation remain unimplemented.\
**Provenance:** Project owner's terminal snippets, Java source shared in chat, previous committed documentation pack v2.6, and GitHub branch inspection. This is **not** an assistant-run Maven verification or audit of the owner's latest local commit.

## Executive status

- Employee and Project CRUD, bidirectional many-to-many join table, direct assignment/unassignment, capacity/status safeguards and pessimistic locking comprise the previously documented backend foundation.
- DTO validation: `AllocationDraftRequest` Java record; `@NotNull`, `@Positive`, `@NotEmpty`, element constraints and `@UniqueProjectIds`; code commit `854787ec521a75029bfa2c57349a25896fc30e3f`.
- The docs v2.6 pack was added to the repository in a separate 34-file documentation commit `432ae813b1a65db7d51c31f6e3497d30bcd1cdb9`. Prior v2.6 documents asserting that docs were not committed describe an **earlier state** and must not be read as the latest status.
- Owner built `AllocationDraftService.validateReferences(AllocationDraftRequest)`, checking employee existence first via `EmployeeRepository.existsById` and then each requested project using `ProjectRepository.existsById`. Missing records throw `NoSuchElementException`. This **only validates IDs**; it neither creates an HTTP session draft nor writes assignments.
- In the shared service source, the project error message initially lacked a separator (`"Project not Found" + projectId`) and the class lacked `@Service`. The owner was advised to fix the message to `"Project not found: " + projectId` and add `@Service`; the owner reports tests green and a local commit, but the final post-change source was **not independently inspected**.

## Tests: reported results

| Checkpoint | Executions | Failures | Errors | Skipped | Evidence boundary |
|---|---:|---:|---:|---:|---|
| M3.1 DTO validation focused suite | 4 | 0 | 0 | 0 | Earlier owner-uploaded output; DTO suite |
| M3.1 pre-service full suite | 71 | 0 | 0 | 0 | Owner-reported summary, 2026-11-20 |
| **Reference-validation service focused suite** | **4** | **0** | **0** | **0** | Owner-pasted test result, 2026-11-30 |
| **Latest full Maven regression suite** | **75** | **0** | **0** | **0** | Owner-pasted result summary, 2026-11-30 |

The four service test scenarios are: missing employee → exception with no project lookup; missing selected project → exception; existing employee plus one existing project → normal return; existing employee plus multiple existing projects → normal return. Mockito isolates repository behavior. The full suite still includes previously implemented PostgreSQL/Testcontainers concurrency coverage for **direct** single-project operations; it does not yet verify draft session state or atomic multi-project confirmation.

## Git / source-of-truth state

- Repository: `Trulyapratim/TeamFlow`; development branch `feat/allocation-draft-validation`.
- DTO code commit: `854787ec521a75029bfa2c57349a25896fc30e3f`.
- Documentation v2.6 commit: `432ae813b1a65db7d51c31f6e3497d30bcd1cdb9`; user supplied commit output and a final clean `git status --short`.
- Owner supplied `git log -3 --oneline`: local service commit **`aa541ae`** (`feat(allocation): validate employee and project references`) follows docs commit `432ae81` and DTO commit `854787e`. The last checked GitHub branch still pointed to `432ae81`; **remote publication has not been verified**.
- GitHub remote feature branch was checked on 2026-11-30 and still pointed to `432ae813b1a65db7d51c31f6e3497d30bcd1cdb9`; service files were not visible at that ref. Local commit and remote push status need reconciliation.
- Before publishing further code, run `git log -1 --oneline`, `git status -sb`, then push and verify with `git ls-remote --heads origin feat/allocation-draft-validation`. Do not claim main is merged: it remains a separate branch unless explicitly merged.

## Next implementation — Session-backed allocation draft

**Contract:** `ALLOCATION_API.md` §3–4. First implement **POST `/api/admin/allocations/draft`** returning HTTP 200 and the IDs in an `AllocationDraftResponse`. Validate request shape and record existence **before** replacing session state; store only minimal IDs, not JPA entities, under session key `TEAMFLOW_ALLOCATION_DRAFT`. Draft creation must not modify `employee_project`.

Follow-up increments: `GET` live review (current database snapshot, no writes); `DELETE` idempotent discard (204); `POST /api/admin/allocations/confirm` with transactional ordered pessimistic locking, state revalidation, all-or-nothing association writes, and session clear only after success. A missing draft should return 404 for GET/confirm. An invalid new request must not erase a previously valid draft. Separate sessions must not share drafts.

**HTTP 404 gap:** Existing global exception advice seen on published branch does not handle `NoSuchElementException`. Add a targeted mapping or domain-specific exception with MVC tests before declaring the POST endpoint's missing-ID → 404 contract complete.

**Security:** `/api/admin/allocations` is a *target* administrator namespace. Spring Security `ADMIN` authorization and CSRF protection are not implemented; test locally only and do not publicly expose these routes.

## Evidence & update protocol

1. This document supersedes dated implementation-status claims in earlier `CURRENT_STATE_*.md` files; those are retained as history.
2. Owner-reported results are distinguished from audited source and independently executed tests.
3. Commit/push the v2.7.1 documentation together with local service commit `aa541ae`, then verify the remote ref. Include the new documentation commit SHA in the next checkpoint; do not backfill it in this archive as if already known.
4. Update `BUILD_TRACKER.md`, `NEXT_MILESTONE_M3_1.md`, `ALLOCATION_API.md`, `TECHNICAL_DESIGN.md`, `CHANGELOG.md`, and evidence index as work proceeds.
