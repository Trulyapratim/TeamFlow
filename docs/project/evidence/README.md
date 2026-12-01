# TeamFlow — Relationship and lifecycle verification evidence (historical and current)

## M3.1 allocation completion — 2026-12-01 (v2.8)

- `allocation-m3-1-completion-2026-12-01.md` records **owner-supplied** 14/14 controller, 4/4 live review, 2/2 confirmation unit, 6/6 PostgreSQL integration (including forced DB write rollback), and 101/101 full regression checkpoints. Implementation commit `8c91165` is synchronized on the feature branch.
- The new evidence is a textual test-result summary; no fabricated screenshots, CI provenance or complete terminal logs. The route-prefix renaming has **not yet** been covered by those pre-refactor runs.
- Earlier screenshots, PostgreSQL evidence notes and original filenames are all retained.



These screenshots were supplied by the project owner on 2026-11-07.

1. `postman-assign-204.png` — `PUT /api/projects/2/employees/5` returned HTTP 204.
2. `dbeaver-association-present.png` — the join query returned one row connecting Project ID 2 (`TeamFlow Association Test`) and Employee ID 5 (`Aman Test`).
3. `dbeaver-association-removed.png` — after `DELETE /api/projects/2/employees/5`, the same filtered join query returned zero rows.
4. `dbeaver-employee-remains.png` — earlier post-removal count result showing Employee ID 5 remains.
5. `dbeaver-project-remains-after-unassignment.png` — follow-up query `SELECT id, project_name FROM project WHERE id = 2` returned Project ID 2 (`TeamFlow Association Test`) after unassignment.
6. `dbeaver-employee-remains-after-unassignment.png` — follow-up query `SELECT id, name, email FROM employees WHERE id = 5` returned Employee ID 5 (`Aman Test`) after unassignment.

Together with the zero-row association result, items 3, 5, and 6 verify that unassignment removes only the join-table row and preserves both parent records. They do not verify deleting either parent while an association still exists.

These are local-development screenshots, not production evidence. Do not include real credentials or production data in future screenshots.


## Project deletion while assigned — 2026-11-07

7. `dbeaver-project-absent-after-delete.png` — query `SELECT * FROM project WHERE id = 4` returned no rows after Project ID 4 was deleted while assigned.
8. `dbeaver-employee-remains-after-project-delete.png` — query `SELECT * FROM employees WHERE id = 9` returned Employee ID 9 (`TF Delete Employee Check`) after the Project deletion.
9. `dbeaver-association-removed-after-project-delete.png` — filtered query against `employee_project` for `project_id = 4 AND employee_id = 9` returned no rows.
10. `postman-get-deleted-project-404.png` — follow-up `GET http://localhost:8080/api/projects/4` returned HTTP 404.

The Project-deletion direction is manually verified for project-row removal, association cleanup, Employee preservation, and subsequent GET behavior. The supplied screenshots do not show the Project DELETE request's own response status. The reverse Employee-deletion direction is documented in the next section.


## Employee deletion while assigned — 2026-11-07

11. `postman-delete-employee-204.png` — retry of `DELETE http://localhost:8080/api/employees/9` returned HTTP `204 No Content` after the local deletion implementation was adjusted.
12. `dbeaver-employee-absent-after-delete.png` — `SELECT * FROM employees WHERE id = 9` returned no rows.
13. `dbeaver-project-remains-after-employee-delete.png` — `SELECT * FROM project WHERE id = 5` returned Project ID 5 (`TF Employee Delete Check 20261107`), confirming it survived Employee deletion.
14. `dbeaver-association-removed-after-employee-delete.png` — `SELECT * FROM employee_project WHERE project_id = 5 AND employee_id = 9` returned no rows.

The pre-delete state was separately confirmed: `PUT /api/projects/5/employees/9` returned 204 and a joined DBeaver query showed one row for Project 5 / Employee 9. The first attempt to delete Employee 9 returned HTTP 409; the three records remained present at that point. After the local implementation adjustment, the retry returned 204 and the four screenshots above document the final state. A follow-up GET of Employee 9 was not captured. The final Java method/source diff was not included in this evidence pack, so the successful runtime/database behavior is verified but the final source is not independently audited here.

Together, the Project-direction evidence above and this Employee-direction evidence establish manual local verification of parent deletion and association cleanup in both directions. They do not replace automated PostgreSQL-backed integration tests.


## M3.1 direct-assignment safeguards — test checkpoint — 2026-11-07

The project owner reported the following terminal test results after adding completed-project rejection, team-capacity checks, capacity-reduction protection, the HTTP 409 exception mapping, and the pessimistic Project-row lookup:

- `ProjectServiceTest`: 17 passed, 0 failures, 0 errors, 0 skipped.
- `ProjectControllerTest`: 13 passed, 0 failures, 0 errors, 0 skipped.
- Full Maven suite (`source .env.local && ./mvnw test`): 47 passed, 0 failures, 0 errors, 0 skipped.

The terminal result was shared as text rather than a screenshot, so no new image file is included. These results verify the reported unit/MVC suite but do not prove PostgreSQL lock serialization. A real PostgreSQL concurrency test remains pending.


## PostgreSQL concurrency integration — 2026-11-10

15. `postgresql-concurrency-integration-2026-11-10.md` — owner-supplied terminal evidence for the Testcontainers-backed `ProjectConcurrencyIntegrationTest`. It records the isolated PostgreSQL 18.6 container, Hibernate's `FOR NO KEY UPDATE` lock SQL, the one-success/one-conflict assertions, and the final `employee_project` count of five. This is a service-level integration test of the direct single-project final-seat race; it is not HTTP end-to-end or multi-project confirmation coverage.

## 2026-11-19 source reconciliation — NOT test evidence

The newer uploaded source contains two concurrency methods annotated `@RepeatedTest(10)`, including the capacity-update-versus-assignment scenario. **No current test output was provided for either repeated scenario or the current full suite**. The 2026-11-10 `postgresql-concurrency-integration-2026-11-10.md` record remains historical evidence of one earlier passing run. The latest source audit is `../CURRENT_STATE_2026-11-19.md`. When new tests run, add evidence with a commit SHA, command, date, runtime versions, executed count, failures, errors and skipped tests. Never backfill a pass without observed output.

## Automated verification — 2026-11-20

- `postgresql-concurrency-full-suite-2026-11-20.md`: owner-provided local Docker/PostgreSQL test evidence, focused 20/20 and full 67/67 successful Maven runs. This supersedes older pending-run notes for the *current* test gate; the earlier evidence remains useful historical context.
- Original pasted terminal artifact is retained in the conversation rather than copied into the documentation ZIP because it contains verbose generated SQL, machine-specific paths and other incidental environment details. The evidence note records its SHA-256.

## Allocation DTO validation — 2026-11-20 (v2.4)

- `allocation-draft-validation-full-suite-2026-11-20.md`: owner-reported 1/1 initial focused test; intentional RED 1 assertion failure in 2 executions; GREEN 2/2 focused tests; full suite 69/69 with no failures/errors/skips. New source/diff and post-change commit SHA are pending. This does **not** establish that allocation HTTP endpoints or draft/session behavior exist.

## Allocation DTO validation — 2026-11-20 (v2.5 latest)

- `allocation-draft-validation-71-tests-2026-11-20.md`: focused revised 4/4 passing from uploaded terminal output; initial full 71-test run failed with 21 Docker/Testcontainers initialization errors; following Docker restart, owner-reported full retry passed **71/71** with no failures/errors/skips. New implementation Git SHA and the revised test-source review remain outstanding.


## 2026-11-20 — Git commit traceability (v2.6)

See `git-commit-dto-validation-2026-11-20.md` for the owner-pasted source-control results. The code commit succeeded (`854787e`), but documentation was **not** included because `docs/project/` did not exist. The owner-reported 71/71 and focused 4/4 tests remain recorded in `allocation-draft-validation-71-tests-2026-11-20.md`.

## Allocation reference-validation and Git checkpoints — 2026-11-30

- `allocation-reference-validation-2026-11-30.md` — Owner-supplied service-level reference-validation result: 4/4 Mockito service tests and 75/75 full regression tests; employee and project missing-ID behavior; final post-refactor source remains unreviewed; local service commit `aa541ae` confirmed from the owner's Git log; remote push pending. No session lifecycle or atomic confirmation has yet been implemented.
- `git-commit-documentation-2026-11-20.md` — Owner terminal evidence establishing v2.6 documentation commit `432ae813b1a65db7d51c31f6e3497d30bcd1cdb9`, 34 documentation files; this closes the earlier 'docs not committed' historical gap.
- `../CURRENT_STATE_2026-11-30.md` — Latest current-state ledger superseding dated implementation-status text in previous checkpoint snapshots.

The 75/75 and 4/4 results were **reported by the owner**. The assistant has not run the code locally or verified the newest local service commit. GitHub remote was last checked at `432ae81` as of 2026-11-30.
