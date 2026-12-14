# M4 — Spring Security Design

## 1. Objective
Introduce authentication requirements and role-based authorization to the TeamFlow backend without breaking existing functionality.

## 2. Current Security Architecture
- Spring Security configured using `SecurityFilterChain`.
- Employee management endpoints (`/api/employees` and `/api/employees/**`) require `ROLE_ADMIN`.
- Project management endpoints (`/api/projects` and `/api/projects/**`) require `ROLE_ADMIN`.
- Allocation management endpoints (`/api/admin/allocations/**`) require `ROLE_ADMIN`.
- All other requests currently require authentication.
- CSRF protection remains enabled.

## 3. Tests Implemented
- `EmployeeSecurityTest` — ADMIN allowed, EMPLOYEE forbidden.
- `ProjectSecurityTest` — ADMIN allowed, EMPLOYEE forbidden.
- `AllocationSecurityTest` — role-based access behavior.
- `EmployeeControllerTest` — updated for authentication and CSRF.
- `ProjectControllerTest` — updated for authentication and CSRF.
- Negative CSRF test verifies requests without a valid CSRF token are rejected before reaching the service.

## 4. Verification
Full regression test command:

`./mvnw test`

Latest result: **108 tests passed, 0 failures, 0 errors, 0 skipped.**

## 5. Planned Work — Not Yet Implemented
- Database-backed `UserAccount` entity.
- BCrypt password hashing and credential verification.
- Real login and logout flow using HTTP sessions.
- Session lifecycle and authentication failure handling.
- EMPLOYEE self-service endpoints with resource ownership checks.
- Further security integration tests.

## 6. Design Decision
Use HTTP session-based authentication for the initial TeamFlow implementation. JWT authentication is not part of the current scope.
See [M4 backend milestones](BACKEND_MILESTONES.md) for current implementation and verification, superseding sections 4–5.
