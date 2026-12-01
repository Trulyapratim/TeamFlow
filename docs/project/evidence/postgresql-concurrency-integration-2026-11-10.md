# PostgreSQL concurrency integration evidence — 2026-11-10

## Result

The project owner ran:

```bash
./mvnw -Dtest=ProjectConcurrencyIntegrationTest test
```

Result reported by Maven:

```text
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The Testcontainers log confirms:

- Testcontainers version: 2.0.5.
- Docker Desktop engine: 29.4.3; Testcontainers connected through the local Docker socket.
- Disposable PostgreSQL image: `postgres:18-alpine`.
- Connected PostgreSQL server version reported by Hibernate: 18.6.
- Isolated database: `teamflow_test` (not the developer's `teamflow` database).
- Spring Boot test context initialized against the container's JDBC URL.

## Scenario covered

`com.teamflow.project.integration.ProjectConcurrencyIntegrationTest`

`concurrentAssignments_shouldNotExceedProjectCapacity`

The test creates a project with `maxTeamSize = 5`, assigns four employees, creates two additional employees, then releases two worker threads from a `CountDownLatch` to compete for the final seat through the real `ProjectService`.

The test asserts:

1. Exactly one call returns `ASSIGNED`.
2. Exactly one call is classified as `CONFLICT` after catching `AllocationConflictException`.
3. A direct SQL count of `employee_project` rows for the project is exactly five.

## Lock evidence

Hibernate's SQL log shows the project lookup emitted a PostgreSQL locking clause equivalent to:

```sql
SELECT ...
FROM project
WHERE id = ?
FOR NO KEY UPDATE OF p1_0;
```

This is the PostgreSQL lock mode Hibernate generated for the configured pessimistic write lock in this run. The log shows the locked lookup in the assignment path.

## Verification boundary

This is a real PostgreSQL-backed service-level concurrency integration test. It verifies the final-seat race exercised by this test and the resulting join-table count. It does **not** yet establish:

- HTTP/controller-level concurrent response behavior end-to-end (the integration test calls `ProjectService` directly and captures the business exception; a separate controller test covers HTTP 409 mapping).
- Concurrent project-capacity updates racing with assignments.
- Multi-project allocation confirmation, ordered locks across multiple projects, or all-or-nothing bulk confirmation; that workflow is not implemented.
- All possible concurrency schedules or all database operations.

The focused integration result was supplied by the project owner as terminal output. The full Maven suite has not yet been rerun after adding this integration test; the previously reported full-suite baseline was 47 tests before this new test was added.
