# PostgreSQL concurrency & full backend test run — 2026-11-20

**Evidence supplied by:** Project owner (pasted terminal output, 2026-11-20 around 00:06–00:07 Asia/Kolkata).  
**Raw artifact:** `Pasted text.txt` in the conversation; SHA-256 of received file: `93739967b5a29dedfc8cbe765c42fe1f6166cc95818239222567aea1d9fad99d`.  
**Git SHA of tested local working tree:** Not supplied.  
**Assistant verification:** Analyzed the owner-provided log; did not independently run Java, Maven, Docker, or PostgreSQL on the owner's Mac.

## Background: initial environment failure (separate prior run)

The earlier `docker info` failed to reach the daemon; `Testcontainers` could not find `/var/run/docker.sock`, producing **20 setup errors in the focused suite** and **21 errors in the full suite** (not failed business assertions). Docker Desktop was then opened with `open -a Docker`. After the daemon started, the reruns below succeeded. Do not confuse these older blocked runs with the successful later runs.

## Focused test execution

```text
Command: ./mvnw -Dtest=ProjectConcurrencyIntegrationTest test
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 7.473 s
Finished at: 2026-11-20T00:06:45+05:30
```

The inspected 2026-11-19 test source defines two scenarios with `@RepeatedTest(10)`:

1. `concurrentAssignments_shouldNotExceedProjectCapacity`
2. `concurrentCapacityUpdateAndAssignment_shouldPreserveCapacity`

## Full clean backend test execution

```text
Commands: source .env.local
          ./mvnw clean test
ProjectConcurrencyIntegrationTest: 20 tests, 0 failures, 0 errors, 0 skipped
ProjectControllerTest: 13 tests, 0 failures, 0 errors, 0 skipped
ProjectServiceTest: 17 tests, 0 failures, 0 errors, 0 skipped
EmployeeControllerTest: 8 tests, 0 failures, 0 errors, 0 skipped
EmployeeServiceTest: 8 tests, 0 failures, 0 errors, 0 skipped
TeamflowBackendApplicationTests: 1 test, 0 failures, 0 errors, 0 skipped
Tests run: 67, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 8.782 s
Finished at: 2026-11-20T00:07:01+05:30
```

## Database connection evidence

```text
Docker server version: 29.4.3
Testcontainers version: 2.0.5
Container image: postgres:18-alpine
Database version reported by Hibernate: 18.6
Database URL shape: jdbc:postgresql://localhost:<dynamic-port>/teamflow_test
Isolation level: READ_COMMITTED
Lock SQL shape: SELECT ... FOR NO KEY UPDATE OF project row
Java runtime: 27
Spring Boot: 4.1.2
```

The JDBC port is dynamically assigned and does not form part of the API contract. The original logs show temporary container creation and startup. Successful test exit and no errors constitute local integration-test evidence for the tested scenarios.

## What this evidence does not prove

- No complete multi-project draft/review/confirm workflow exists yet in the audited source.
- The 20 repetitions are tests of two scenarios, not proof of every possible concurrent schedule.
- The source ZIP and local executed working tree are not tied by a recorded commit hash.
- This test output is not production deployment or live-user verification.

**Decision:** Mark the PostgreSQL test-verification gate completed; keep overall M3.1 in progress.
