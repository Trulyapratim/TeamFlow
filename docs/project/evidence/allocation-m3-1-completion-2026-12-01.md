# Allocation M3.1 — Owner-supplied completion evidence (2026-12-01)

**Feature branch:** `feat/allocation-draft-validation`  
**Published implementation commit:** `8c91165` — `feat(allocation): implement live review and atomic multi-project confirmation`  
**Prior local code commit now visible in history:** `e14004c` — `feat(allocation): implement session-backed draft lifecycle`  
**Previous documentation commit:** `869db4f` — `docs: record allocation reference validation v2.7.1`  
**Source:** owner-pasted Maven summary lines and local `git status -sb` / `git log -3 --oneline`; latest GitHub controller source inspected independently. Full raw terminal logs were not archived in this pack.

## Owner-reported test runs

- `./mvnw -Dtest=AllocationDraftControllerTest test`: **14 runs, 0 failures, 0 errors, 0 skipped** after adding confirmation HTTP tests.
- `./mvnw -Dtest=AllocationReviewServiceTest test`: **4 runs, 0 failures, 0 errors, 0 skipped**.
- Confirmation service unit test checkpoint: **2 runs, 0 failures, 0 errors, 0 skipped**. Staged file was named `AllocationConfirmationResponseTest.java`; test invocation history mentioned `AllocationConfirmationServiceTest`, so inspect actual class name when troubleshooting.
- `./mvnw -Dtest=AllocationConfirmationIntegrationTest test`: initially **5 runs**, then **6 runs** after adding a database-write rollback test; both sets passed with zero failures/errors/skips.
- Full suite `./mvnw clean test`: **101 runs, 0 failures, 0 errors, 0 skipped**.

## What these tests cover

- HTTP draft create/read/delete, validation, session isolation, 404/409 exception mapping, successful confirm clears draft, failing confirm retains draft.
- Live review active/space available, completed, full, and already-assigned conditions.
- Successful confirmation persists employee-project relationships; completed-project validation stops all inserts.
- Concurrent confirmation race for one remaining seat is repeated three times, with only one successful assignment and final SQL join-table count of one.
- An intentionally added PostgreSQL `CHECK` constraint blocks a later project insert; the surrounding transaction aborts and both join-table assignment counts remain zero (database-write failure rollback).

## Provenance and limitations

- Existing `AbstractPostgresIntegrationTest` launches Dockerized `postgres:18-alpine`. The test method and count were provided by the owner; the GitHub connector was used to check test support in the published branch before this checkpoint.
- No production-load or cross-node concurrency guarantee is inferred from three repetitions.
- Full suite test pass does not imply route renaming was tested; at the time of the observed `101/101` result, controller route remained singular `/api/admin/allocation`.
- No ADMIN authentication/authorization is present yet. Do not deploy these routes as admin-secure until security milestone is implemented.
- No raw test log screenshots were provided; treat this Markdown as **owner-supplied summary evidence**, not a fabricated CI run or screenshot.
