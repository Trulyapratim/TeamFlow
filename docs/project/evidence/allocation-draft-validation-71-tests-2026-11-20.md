# TeamFlow — Allocation draft validation: 71-test checkpoint

**Date:** 2026-11-20 (Asia/Kolkata)  
**Milestone:** M3.1, request-level validation/refactoring  
**Provenance:** Project owner provided console summary in conversation; the assistant did not run the tests on the owner's workstation.  
**Git commit reported after the tests:** `854787ec521a75029bfa2c57349a25896fc30e3f` (four DTO/validation/test Java files). The previously reported pre-DTO baseline was `7d553f921ad9014f5dbc353e7cb4c020649e5be4`. The commit was created after the successful test result was reported; exact test-time working-tree/commit identity is not independently proven.

## Sequence of evidence

1. DTO/duplicate-ID implementation initially yielded a reported `AllocationDraftRequestTest` focused result of **2 run, 0 failures, 0 errors, 0 skipped**, and a reported full suite of **69 run, 0 failures, 0 errors, 0 skipped** (v2.4 evidence).
2. The project owner then shared the source text of `AllocationDraftRequest`, `UniqueProjectIds`, `UniqueProjectIdsValidator`, and the original two JUnit test methods; an assistant code review found the core logic reasonable and recommended more precise duplicate-violation assertions and two additional boundary tests (null employee ID and null project list). The exact revised four-test source has not been re-shared.
3. **Focused run**: owner uploaded terminal log after adding two additional tests: `AllocationDraftRequestTest`: **4 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS** at **2026-11-20 12:42:28 +05:30**.
4. **First full-suite attempt**: owner uploaded log: **71 run, 0 assertion failures, 21 environment errors, 0 skipped; BUILD FAILURE** at **12:42:34 +05:30**. Cause: Testcontainers could not find Docker socket `/var/run/docker.sock`; this is an integration-test infrastructure error, not a Java assertion failure. All four DTO tests passed within this run.
5. **Retried full suite**: owner then reported: `Tests run: 71, Failures: 0, Errors: 0, Skipped: 0`. This is the latest successful full-suite result by owner report. The complete new successful log was **not** supplied.
6. **Code commit after verification**: owner pasted commit output identifying new SHA `854787ec521a75029bfa2c57349a25896fc30e3f`; the commit includes four Java source/test files. Final `git status --short` was empty. Attempted `git add docs/project` failed because the path was absent. See `git-commit-dto-validation-2026-11-20.md`.

## Verification boundary

- The latest owner-reported summary supports that the **current 71 executed tests are green**, including four allocation DTO tests. This does not prove that every possible validation edge case is tested.
- The assistant has reviewed text of the original two-test DTO implementation, but **not the revised four-test source**. In particular, confirm that the duplicate validator test asserts a violation on `projectIds` with the expected constraint message and that the two new null tests contain meaningful assertions.
- No allocation REST endpoint, server-side session draft, existence checks, review endpoint, or atomic multi-project confirmation has been implemented or verified in this checkpoint.
- An unchanged status/version for Docker/PostgreSQL in the retry is **not** independently established by the latest abbreviated successful output. Previous PostgreSQL-backed test evidence remains in `postgresql-concurrency-full-suite-2026-11-20.md`.

## Next verification / traceability tasks

- Inspect the final revised `AllocationDraftRequestTest.java` (the pasted version was earlier, with two tests), despite the now-committed four-test suite.
- Code commit `854787e` is complete; sync documentation to `docs/project/` and create a **separate docs commit**. Record its SHA. If exact test-versus-commit equivalence is required, rerun the full tests at the committed checkout.
- Begin service-level existence checks for employee/project IDs in the next TDD increment. Do not modify existing valid session draft state when invalid input is supplied (when sessions are later implemented).
