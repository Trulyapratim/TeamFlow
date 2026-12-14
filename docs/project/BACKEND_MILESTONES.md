# Backend milestones and API contracts

## M4.1 · v2.9 — Implement database user lookup and BCrypt

Account usernames map to Spring roles and enabled flags. Before upgrading an existing database with user_accounts, back it up and run src/main/resources/db/migration/V1__account_sessions.sql once using psql with ON_ERROR_STOP. This manual, idempotent baseline adds password-change and session-version defaults. Empty databases use the existing Hibernate schema setup.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 114, Failures: 0, Errors: 0, Skipped: 0

## M4.2 · v3.0 — Authenticate JSON requests using HTTP sessions

GET /api/auth/csrf returns token and headerName. Send that header with cookies on every write. POST /api/auth/login with username and password returns username, role, employeeId and passwordChangeRequired, also available at GET /api/auth/me. Refresh CSRF after login and POST /api/auth/logout (204). Sessions expire after 30 idle minutes. Use prod profile over HTTPS. Missing authentication returns 401, forbidden roles and invalid CSRF return 403.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 115, Failures: 0, Errors: 0, Skipped: 0

## M4.3 · v3.1 — Provision employee logins and revoke stale sessions

Set TEAMFLOW_BOOTSTRAP=true with TEAMFLOW_ADMIN_USERNAME and TEAMFLOW_ADMIN_PASSWORD for first startup only. Remove afterward. Existing admins are preserved. ADMIN POST /api/admin/employees/{employeeId}/account with initialPassword returns 201 and accountId. PATCH /api/admin/accounts/{accountId}/status accepts enabled. Employee usernames follow lowercase trimmed email. POST /api/auth/change-password requires currentPassword and newPassword (12+ characters, max 72 UTF-8 bytes). Change temporary passwords before business operations, then log in again. Account version checks reject stale sessions on the next API request. Employee deletion removes its login.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 116, Failures: 0, Errors: 0, Skipped: 0

## M5.1 · v3.2 — Expose employee self-service profile and projects

EMPLOYEE GET /api/employee/me returns own id, name, designation, email and salary. GET /api/employee/my-projects returns projectId, projectName, clientName, startDate and status ordered by project ID. Identity comes from the authenticated login. Unlinked accounts are forbidden.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 117, Failures: 0, Errors: 0, Skipped: 0

## M5.2 · v3.3 — Report project capacity and assignment membership

ADMIN GET /api/projects/{id}/employees and /api/employees/{id}/projects return arrays or 404 for absent parents. GET /api/admin/allocations lists assignment pairs (paged from M5.3). Project responses add assignedEmployeeCount, remainingCapacity and utilizationPercentage rounded to two decimals. Hibernate subselect fetching groups membership reads. Integration coverage authenticates an admin, creates and confirms a draft and reads both sides.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 118, Failures: 0, Errors: 0, Skipped: 0

## M5.3 · v3.4 — Page and filter directories and assignment reports

ADMIN GET /api/employees/search supports search across name, email and designation, exact designation and assigned. GET /api/projects/search supports project or client search, status and hasCapacity (open places and not completed). GET /api/admin/allocations supports employeeId, projectId, status and employee or project name search. Filters combine with AND. Text search is literal, trimmed and case-insensitive.

Each response contains content, page, size, totalElements, totalPages, first and last. Default page=0 and size=10 (1–100). Use sort=name,desc for example. Employee fields are id, name, email, designation, salary. Project fields are id, projectName, clientName, startDate, budget, maxTeamSize, status. Assignment fields are employeeId, employeeName, projectId, projectName, status. Default order and tie-breakers use ascending IDs, employee first for pairs. Invalid sort, bounds or filter types return 400. Existing employee and project lists remain arrays.

Final checks cover browser CSRF headers, session rotation, account migration replay and authenticated draft confirmation. Next milestone is M6 React integration.

Verified with Java 21, PostgreSQL Testcontainers and sh mvnw test. Tests run: 120, Failures: 0, Errors: 0, Skipped: 0
