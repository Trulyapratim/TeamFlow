# TeamFlow — Current State (M3.1 DTO validation checkpoint)

**Date:** 2026-11-20 (Asia/Kolkata)  
**Documentation version:** 2.6  
**Current milestone:** M3.1 — partial allocation request validation; draft/review/confirm workflow not yet built.  
**Source baseline:** Earlier static audit of `TeamFlow-main (1).zip` (2026-11-19), plus source pasted by the project owner for the first two DTO tests and three new production classes; revised four-test source not yet re-reviewed.  
**Git baseline:** `7d553f921ad9014f5dbc353e7cb4c020649e5be4` (pre-DTO); **latest code commit:** `854787ec521a75029bfa2c57349a25896fc30e3f` on `feat/allocation-draft-validation`. Latest `git status --short` reported no changes. **Docs not yet committed.**  
**Latest evidence:** `evidence/allocation-draft-validation-71-tests-2026-11-20.md` and `evidence/git-commit-dto-validation-2026-11-20.md`.

## Verification status

| Checkpoint | Executions | Failures | Errors | Skipped | Provenance |
|---|---:|---:|---:|---:|---|
| Older PostgreSQL concurrency focused suite | 20 | 0 | 0 | 0 | Owner-uploaded successful terminal log, before DTO changes |
| Older full backend suite | 67 | 0 | 0 | 0 | Owner-uploaded successful terminal log, before DTO changes |
| First DTO focused suite | 2 | 0 | 0 | 0 | Owner-reported summary, v2.4 |
| Earlier full suite with DTO | 69 | 0 | 0 | 0 | Owner-reported summary, v2.4 |
| **Revised DTO focused test** | **4** | **0** | **0** | **0** | Owner-uploaded log, `BUILD SUCCESS`, 2026-11-20 12:42:28 IST |
| Full suite while Docker unavailable | 71 | 0 | 21 | 0 | Owner-uploaded log, `BUILD FAILURE`; PostgreSQL Testcontainers initialization blocked |
| **Latest full suite rerun** | **71** | **0** | **0** | **0** | Owner-reported result line; latest success log not uploaded |

## What is implemented and evidenced

- Existing CRUD, many-to-many association, direct assignment/unassignment, capacity/status safeguards and pessimistic project-row locking remain the audited backend foundation.
- The new `AllocationDraftRequest` record and `@UniqueProjectIds`/`UniqueProjectIdsValidator` source were pasted and reviewed. The validator compares list size with `HashSet` size, retaining the original list so duplicate IDs are rejected rather than silently deduplicated.
- Jakarta structural checks and the custom duplicate rule have focused green tests. Two extra boundary tests were requested for a null employee ID and a null project list; the owner-uploaded terminal log confirms the focused suite now contains four passing tests. **The updated four-test source itself has not been re-shared.**
- The latest 71-test clean full-suite result was supplied as a short summary by the owner after correcting the Docker environment issue. The user subsequently committed the four new Java files as `854787e` and reported a clean working tree. This is the current committed code checkpoint; it does not independently prove the earlier test-time working tree state or replace the omitted detailed successful test log.

## Source-control traceability and documentation sync

- Commit output shows four Java files, 193 insertions, and commit `854787e` created on `feat/allocation-draft-validation`.
- `git add docs/project` failed with `fatal: pathspec ... did not match any files`, so no documentation files were included in that commit. The later commit succeeded regardless.
- The owner pasted a clean final `git status --short` (no output). A separate documentation commit remains necessary.

## What is not yet built or verified

- Employee/project existence checks in a draft service; absence of IDs must be handled before any session draft is stored/replaced.
- Allocation draft POST/GET/DELETE endpoints, per-session storage and isolation, read-only live review, and atomic all-or-nothing multi-project confirmation.
- API/controller and PostgreSQL integration tests for the session workflow; Spring Security/ADMIN authorization; React UI; deployment, migrations, CI.

## Next action

1. Review final revised `AllocationDraftRequestTest.java`, especially duplicate violation path/message assertions and two null boundary tests. Check `git diff --check`.
2. Extract v2.6 documentation; create `docs/project/` in the repository, copy the extracted `teamflow-docs/` contents into it, review staged files and commit documentation separately. The code has **already been committed** as `854787e`; do not repeat the code commit. Record the documentation commit SHA.
3. Begin TDD for **service-level employee/project existence validation**; build and test one small use case at a time before introducing session mutation.

## Evidence policy

An owner's Maven summary is credible project evidence of the reported test result, but is not the same as the assistant executing Maven, reviewing a Git commit, or proving untested edge cases. The 71-run result is a testing checkpoint only; the entire M3.1 allocation workflow is still **in progress**. Do not treat the temporary Docker failure as a business-logic regression.
