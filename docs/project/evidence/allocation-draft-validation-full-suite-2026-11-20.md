# TeamFlow — M3.1 allocation DTO validation and regression checkpoint

**Date reported:** 2026-11-20 (Asia/Kolkata; exact command timestamp not supplied)  
**Source:** Project owner's chat-reported Maven summary; the assistant did not run the code or inspect the newly created three Java files  
**Status:** Reported tests passed; implementation review and Git commit association still pending

## Reported results

| Run / phase | Tests run | Failures | Errors | Skipped | Evidence |
|---|---:|---:|---:|---:|---|
| Initial `AllocationDraftRequestTest` after structural validation | 1 | 0 | 0 | 0 | Owner-reported Maven summary |
| Duplicate-ID regression test **before** custom constraint | 2 | 1 | 0 | 0 | Expected JUnit assertion failure: `shouldRejectDuplicateProjectIds:74`, `Duplicate project IDs must be rejected ==> expected: <false> but was: <true>` |
| `AllocationDraftRequestTest` **after** custom constraint | 2 | 0 | 0 | 0 | Owner-reported Maven summary |
| Full regression command `./mvnw clean test` after DTO work | 69 | 0 | 0 | 0 | Owner-reported Maven summary (`Tests run: 69, Failures: 0, Errors: 0, Skipped: 0`) |

The RED result was a test **failure**, not an application exception (`Errors: 0`). The later GREEN and regression results support the expected behavior under the reported test setup. The first two tests cover a combination of structural and duplicate inputs, not two separate complete feature flows.

## What was built during the guided increment (reported; not source-audited)

The suggested implementation consists of:

- `com.teamflow.allocation.dto.AllocationDraftRequest` (record) with `@NotNull`, `@Positive`, `@NotEmpty`, and element-level list constraints.
- `com.teamflow.allocation.validation.UniqueProjectIds` (custom Jakarta constraint annotation).
- `com.teamflow.allocation.validation.UniqueProjectIdsValidator` (checks `new HashSet<>(projectIds).size() == projectIds.size()`, returns `true` for a null list so the separate `@NotEmpty` handles null/empty).
- `com.teamflow.allocation.dto.AllocationDraftRequestTest` (two JUnit tests, one for structural cases and one detecting duplicates).

These paths and code details reflect the proposed instructions and owner's test feedback; **the post-change source files or diff were not uploaded and have not been independently inspected**. Do not claim the source has been reviewed or that this DTO is wired to a REST controller.

## Version and traceability boundary

- **Previous clean baseline commit supplied by owner:** `7d553f921ad9014f5dbc353e7cb4c020649e5be4`. `git status --short` was empty at the time that baseline was discussed. It identifies the **pre-allocation-DTO** state.
- **69-test state:** No new `git rev-parse HEAD`, `git status --short`, or commit of the added DTO/validator/tests/docs supplied yet. Therefore **do not attribute the 69/69 result to baseline commit `7d553f9`**.
- Existing database concurrency proof remains in `postgresql-concurrency-full-suite-2026-11-20.md`: two repeated scenarios, 20/20, and earlier 67/67 full baseline.
- No new PostgreSQL business-flow integration test is established by the new DTO unit tests. There is no evidence yet for existence checks, sessions, review, or atomic confirmation.

## Follow-up verification

1. Review the four Java source/test files (or `git diff`) to confirm placement, annotations, null behavior, test assertions and formatting.
2. Strengthen boundary-case coverage if needed: null/zero employee ID, null/empty list, null/zero/negative list elements, unique IDs and duplicates.
3. Preserve evidence of the full Maven success summary. Record the eventual commit SHA and clean status after committing code and synchronized `docs/project/`.
4. Only then proceed to draft service-level employee/project existence checks; keep invalid inputs from overwriting a valid session draft once that session feature exists.
