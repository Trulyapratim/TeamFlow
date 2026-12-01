# TeamFlow — AI Collaboration and Context Protocol

**Version:** 0.3  
**Last updated:** 2026-11-06

## 1. Purpose

A long conversation is useful for collaboration, but it is not a reliable project database. Details can become stale, context can be missed, and an assistant can state an assumption as though it were a verified fact.

These files are the durable project record. Chat history is useful context, but it is not the source of truth when it conflicts with the current repository or approved documentation.

Documentation reduces context drift; it cannot guarantee that an AI system will never hallucinate. We therefore use explicit verification and evidence.

## 2. Source-of-truth order

When information conflicts, use this order:

1. **Current repository code and executable behavior** — what actually exists.
2. **Passing automated tests and recorded manual verification** — what has been demonstrated to work.
3. **Approved project documentation** — intended behavior and accepted decisions.
4. **Current milestone tracker** — progress, blockers, and evidence pointers.
5. **Chat history** — discussion and temporary context only.

If code conflicts with the documentation, do not silently choose one. Report the conflict and update either the code or the documentation after an explicit decision.

## 3. Rules for the assistant

The assistant should:

- Read the relevant project documents before proposing implementation changes.
- Distinguish clearly between **confirmed**, **proposed**, **assumed**, and **unknown** information.
- Never claim that code, tests, commits, deployments, or fixes exist unless evidence was provided or inspected.
- Avoid inventing filenames, class names, endpoints, database columns, test results, versions, or deployment URLs.
- Check current official documentation when framework versions, APIs, hosting plans, or security guidance may have changed.
- Prefer small, reviewable implementation steps over large unexplained code dumps.
- Explain the Spring/Java concepts needed for the current feature before or while implementing them.
- Ask for the relevant source file, error output, or repository state when it is needed to diagnose a problem; do not guess at unseen code.
- Update the design record when a decision changes and the tracker when implementation status changes.
- Preserve already accepted decisions unless new evidence justifies a change.

## 4. Rules for the project owner

The project owner should:

- Keep the latest documentation in the Git repository.
- Share the relevant current files or repository state when starting a new chat.
- Run commands and tests locally and share exact output when asked.
- Confirm whether suggested changes were actually applied.
- Avoid marking work done until it is present in the repository and verified.
- Tell the assistant when a deliberate design change has been made outside the chat.

## 5. Standard feature workflow

For every feature, follow this sequence:

1. **Requirement:** Identify the requirement and acceptance criteria in `PROJECT_BRIEF.md`.
2. **Concept:** Explain the Spring Boot, Java, database, or React concepts involved.
3. **Design:** Identify the classes, DTOs, endpoints, tables, and validation rules to change.
4. **Implementation:** Make one coherent change at a time.
5. **Verification:** Run relevant tests and/or manual checks; inspect actual results.
6. **Review:** Compare actual behavior with acceptance criteria and inspect edge cases.
7. **Documentation:** Update technical decisions and API/design notes where needed.
8. **Tracker:** Record status, files changed, tests, evidence, blockers, and next action.
9. **Documentation pack:** After each significant milestone, synchronize every affected document, increment the documentation-pack version, and produce a refreshed ZIP for the project owner. Keep unverified work explicitly pending.
10. **Commit:** Commit a coherent, working change to Git.

## 6. End-of-session checkpoint

At the end of each work session, produce a factual checkpoint:

- What was implemented (not merely discussed).
- Which files/classes/endpoints changed.
- Which commands and tests were run, and their exact outcome.
- What remains incomplete.
- Any blocker or design decision.
- The next single recommended action.
- Which documentation files were updated.
- Whether a refreshed documentation ZIP was produced.

Update `BUILD_TRACKER.md` before concluding the session. After each significant milestone, provide the refreshed documentation pack; do not rely on chat history as the project record.

## 7. Starting a new chat

Provide the latest documentation pack and, where possible, the repository or the relevant source files. Start with this instruction:

> We are continuing TeamFlow. Treat the attached documentation and current repository as the source of truth. First read the project brief, technical design, and build tracker. Summarize the confirmed current state, identify any conflicts or missing evidence, and continue from the recorded next action. Do not assume that a proposed task has been implemented.

If the repository has changed since the tracker was last updated, inspect the repository and reconcile the tracker before coding.

## 8. Status and evidence discipline

Use the following distinctions:

- **Discussed:** mentioned in conversation only.
- **Designed:** documented, but not implemented.
- **Implemented:** code exists, but has not necessarily passed verification.
- **Tested:** a test or manual check was run; record its outcome.
- **Verified:** the relevant acceptance criteria passed with evidence.
- **Deployed:** a specific commit is running in the target environment; record the URL and commit/release identifier.

Do not convert one status into another without evidence.

## 9. Handling uncertainty and changes

When requirements or technical facts are unclear:

1. State what is known.
2. State what is unknown or assumed.
3. Explain why the uncertainty matters.
4. Recommend the smallest safe way to resolve it.
5. Record the decision and its date once confirmed.

For an approved scope/design change, update the affected requirement, technical design/ADR, acceptance criteria, and tracker. Add a short change-log entry with the reason.

## 10. Repository-backed source-of-truth gate — added 2026-11-19

- Store this documentation pack in the same Git repository as the code under `docs/project/` (the currently supplied source ZIP does not contain the docs).
- Every new milestone evidence entry should include a Git commit SHA, command executed, environment, outcome and timestamp. Treat an uploaded ZIP without `.git` as a **snapshot**, not proof of an actual commit or deployed version.
- Mark statuses precisely: **in code**, **owner-reported tested previously**, **verified on current commit**, **designed only**, or **not started**. `@Test`/`@RepeatedTest` annotations prove test source exists, not that the tests passed.
- When the code is more recent than the documentation, update the current-state section and changelog, preserve prior evidence as history, and avoid silently overwriting older test outcomes.
- If a verification command fails, capture its output and blocker; do not mark the milestone verified until it passes.
