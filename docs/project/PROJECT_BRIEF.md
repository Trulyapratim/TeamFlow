# TeamFlow — Project Brief

> **Current through M5.3 (v3.4).** See [verified backend contracts](BACKEND_MILESTONES.md). Older status and route proposals below are historical. Management uses /api/employees and /api/projects, allocation uses /api/admin/allocations, and self-service uses /api/employee. React integration remains M6.

**Documentation version:** 0.3 (implementation-status correction only)  
**Status:** Planning / requirements baseline  
**Last updated:** 2026-11-19 (requirements unchanged)

## 1. Project overview

TeamFlow is a full-stack Employee & Project Allocation Management System for a small or medium-sized organization. It gives administrators a central place to manage employee records, manage projects, allocate employees to multiple projects, review team capacity, and inspect assignments. Employees can sign in and view their own project assignments.

The project is based on the supplied Set B examination problem statement, but the implementation will use a modern REST-based architecture:

- **Backend:** Java with Spring Boot.
- **Frontend:** React.
- **Database:** PostgreSQL.
- **Persistence:** Spring Data JPA with Hibernate.
- **Authentication:** Spring Security with server-side HTTP sessions, not JWT in the initial release.

The goal is both to deliver a demonstrable portfolio application and to learn Spring Boot by implementing a real, coherent backend rather than copying a tutorial project.

## 2. Problem being solved

Organizations need to understand who is working on which projects and whether each project has enough team capacity. Without a shared system, administrators may have to maintain assignments manually, duplicate allocations, or lose track of completed projects and team limits.

TeamFlow will centralize employee and project data, enforce allocation rules, and provide role-appropriate views of project assignments.

## 3. Goals

1. Build a working full-stack application with a React UI and Spring Boot REST API.
2. Implement employee and project CRUD operations.
3. Support a bidirectional many-to-many Employee–Project relationship.
4. Provide a review-and-confirm allocation workflow with server-side draft state.
5. Enforce business rules consistently in the backend and, where appropriate, at the database level.
6. Implement session-based authentication and role-based authorization.
7. Test the important business rules and API behavior.
8. Deploy a public demonstration and maintain professional project documentation.
9. Use each feature to learn Spring Boot, JPA/Hibernate, Spring Security, testing, and deployment concepts.

## 4. Non-goals for the first release

The first release will not include:

- Microservices or distributed system infrastructure.
- Kafka, Redis, Kubernetes, or a message broker.
- Payroll processing or salary disbursement.
- Timesheets, attendance, leave management, or task-level project planning.
- Real-time chat or notifications.
- A complex approval hierarchy.
- JWT-based authentication.
- Mobile applications.

These may be considered later only if a real requirement emerges.

## 5. Users and roles

### 5.1 Administrator (`ADMIN`)

The administrator can:

- Sign in and sign out.
- View dashboard statistics.
- Create, list, view, update, and delete employee records.
- Create, list, view, update, and delete project records.
- Start an allocation draft by selecting an employee and one or more projects.
- Review the draft, including relevant project status and team capacity.
- Confirm a valid allocation.
- View allocation information across the organization.

### 5.2 Employee (`EMPLOYEE`)

An employee can:

- Sign in and sign out.
- View their own profile information.
- View the projects to which they are assigned.
- Not access administrator-only employee, project, or allocation management operations.

### 5.3 Account provisioning

Employee accounts will be provisioned by an administrator or by a controlled seed/bootstrap process. An administrator account must be created securely for the first deployment. Credentials must not be committed to source control or hardcoded into the application.

The exact invitation/password-reset workflow is a later design decision. The first release may use administrator-created accounts with an initial password that must be changed, provided that this is implemented safely.

## 6. Functional requirements

### 6.1 Employee management

The Employee business record contains:

- `employeeId` — primary key.
- `employeeName` — required name.
- `email` — required and unique business email.
- `designation` — employee designation or job title.
- `salary` — monetary amount, represented with an appropriate decimal type.

Required operations:

- Add an employee through a React form.
- Display employees in a table with appropriate search/filtering and pagination.
- Load an existing employee into an edit form.
- Update employee details.
- Delete an employee while removing its project-association rows safely; do not delete the associated projects.
- Validate required fields and unique email addresses.

**Credential separation:** The examination paper includes a `password` field in its Employee entity. TeamFlow will not store a plain-text password in the Employee record. Authentication credentials belong in a separate account model and must be stored as a secure password hash. See `TECHNICAL_DESIGN.md`.

### 6.2 Project management

The Project business record contains:

- `projectId` — primary key.
- `projectName` — required project name.
- `clientName` — client or department name.
- `startDate` — project start date.
- `budget` — monetary amount, represented with an appropriate decimal type.
- `maxTeamSize` — positive maximum number of employees allowed on the project.
- `status` — `PLANNED`, `ACTIVE`, or `COMPLETED`.

Required operations:

- Add a project.
- Display all projects.
- View project details and assigned employees.
- Update project information and status.
- Delete a project safely by removing association rows, not employee records.
- Prevent allocations to completed projects.
- Prevent the project team from exceeding `maxTeamSize`.

### 6.3 Employee–Project allocation

The application must support a **bidirectional many-to-many** relationship:

- One employee can be assigned to multiple projects.
- One project can have multiple employees.
- Both sides of the relationship must be navigable in the application model.
- The database must prevent duplicate employee/project pairs.

Required workflow:

1. Administrator opens the allocation form.
2. Administrator selects one employee and one or more projects loaded from the database.
3. The backend stores the temporary selection in the authenticated HTTP session.
4. Administrator opens a review page showing the employee, selected projects, project statuses, existing team sizes, and remaining capacity.
5. Administrator confirms the allocation.
6. The backend revalidates all rules and persists the associations transactionally.
7. On success, the temporary draft is cleared and the final assignment details are displayed.
8. On validation failure, the draft is retained where safe and a meaningful error is returned.

**Implementation status (source audit 2026-11-19):** The first relationship increment is implemented: bidirectional JPA mapping, join table, and direct `PUT`/`DELETE` association endpoints under `/api/projects/{projectId}/employees/{employeeId}`. Direct single-project completed-status rejection, capacity enforcement, and capacity-update protection are implemented. The newer source contains two `@RepeatedTest(10)` concurrency scenarios, but a current passing run has **not** been supplied. Bulk atomicity, ordered multi-project locking, and the session-backed draft/review/confirm workflow remain unimplemented. Direct association endpoints do not by themselves satisfy the full allocation requirement. See `CURRENT_STATE_2026-11-19.md`.

**Detailed M3.1 design baseline:** See `ALLOCATION_API.md` for the concrete session-draft lifecycle, initial request/response DTOs, endpoint statuses, validation semantics, transactional confirmation, and concurrency policy. This design is documented but not implemented yet.

### 6.4 Authentication and authorization

- Support login and logout.
- Authenticate users using email/username and password.
- Store password hashes only; never store or log raw passwords.
- Use server-side HTTP sessions for authenticated identity.
- Restrict administrator APIs to `ADMIN`.
- Restrict employee views to the authenticated employee's own data.
- Invalidate the session on logout.
- Handle missing, invalid, or expired sessions with suitable HTTP responses.
- Protect state-changing requests against CSRF because the browser will automatically send session cookies.

### 6.5 Request filters and web concepts

The Spring Boot application will demonstrate the relevant modern equivalents:

- Spring Security's filter chain for authentication and authorization.
- A custom `OncePerRequestFilter` for request logging/correlation, without logging secrets.
- Session management through Spring Security and `HttpSession`.
- Centralized API error handling through `@RestControllerAdvice`.

Servlet `RequestDispatcher.forward()` and `include()` are server-rendered servlet techniques. They are not part of the normal React + REST request flow and will not be artificially used in business endpoints. If a separate examination demonstration is needed, it should be a clearly isolated demo rather than an architectural dependency.

The classic server-rendered Post/Redirect/Get pattern is also not directly reproduced by a JSON API. The React client will handle successful navigation and refresh/update its data after a successful mutation. Duplicate submissions will be handled through backend validation and appropriate request-state controls.

## 7. Business rules

These rules must be enforced in the backend service layer. Critical uniqueness/capacity constraints should also be supported by database constraints or locking where applicable.

1. An employee cannot be allocated to the same project more than once.
2. An employee may be allocated to multiple different projects.
3. A project may have multiple employees.
4. A completed project cannot receive new allocations.
5. A project's assigned employee count cannot exceed `maxTeamSize`.
6. The employee and every selected project must exist.
7. An allocation confirmation must revalidate the current database state; the review screen is not authoritative because data may change between review and confirmation.
8. A failed bulk confirmation must not leave only some selected project assignments saved.
9. Deleting an employee removes their association rows but does not delete projects.
10. Deleting a project removes its association rows but does not delete employees.
11. Only an administrator can create or modify allocations.
12. An employee can view only their own profile and assignments.

**Concurrency note:** Two administrators could try to fill the last available team slot at the same time. The implementation must not rely only on a UI check. Before declaring the allocation module complete, test concurrent/near-concurrent confirmations and choose an appropriate database locking or transactional strategy.

## 8. High-level user stories

- As an administrator, I want to create an employee so that the organization can maintain its employee directory.
- As an administrator, I want to edit or remove an employee so that employee information stays accurate.
- As an administrator, I want to create and update projects so that active work is represented in the system.
- As an administrator, I want to allocate one employee to several projects so that responsibilities can be tracked.
- As an administrator, I want to review team capacity before confirming an allocation so that project limits are respected.
- As an administrator, I want to see all project assignments so that I can understand resource distribution.
- As an employee, I want to see my assigned projects so that I know which projects I am part of.
- As a user, I want protected login sessions so that unauthorized people cannot access private operations.

## 9. Quality requirements

- Keep the backend layered and maintainable; controllers must not contain business logic or database access code.
- Use request/response DTOs rather than exposing JPA entities directly through the API.
- Validate user input and return consistent, understandable error responses.
- Use transactions for multi-step operations that must succeed or fail together.
- Prevent plaintext password storage and accidental credential logging.
- Do not expose salary or other private employee information to unauthorized roles.
- Use database migrations for schema changes once the schema is under active development; avoid relying on automatic schema mutation in production.
- Keep secrets and environment-specific configuration outside source control.
- Provide automated tests for critical business rules.
- Make the application usable on common desktop and mobile browser sizes.

## 10. First-release acceptance criteria

The first release is acceptable when all of the following are true:

- [ ] An administrator can log in and log out.
- [ ] An employee account can log in and log out.
- [ ] An unauthenticated user cannot access protected APIs.
- [ ] An employee cannot access administrator-only APIs.
- [ ] Admin can complete employee CRUD operations.
- [ ] Admin can complete project CRUD operations.
- [ ] Employee–Project is implemented as a bidirectional many-to-many association with a join table.
- [ ] The database prevents duplicate employee/project pairs.
- [ ] Admin can create, review, and confirm an allocation draft.
- [ ] The backend rejects allocations to completed projects.
- [ ] The backend rejects allocations that exceed team capacity.
- [ ] A failed multi-project allocation does not partially persist.
- [ ] Admin can view project assignments.
- [ ] Employees can view only their own projects.
- [ ] Important service and API tests pass.
- [ ] The deployed application can connect to its production database.
- [ ] The repository includes setup instructions, architecture, ER diagram, API notes, tests, and deployment instructions.

## 11. Success measures

- The application can be demonstrated from login through employee/project CRUD and allocation confirmation.
- Critical business rules have automated tests.
- A reviewer can clone the repository and follow the README to run the application locally.
- The live demo is accessible and does not rely on committed secrets or local-only data.
- The developer can explain the request lifecycle, dependency injection, entity mapping, transactions, session authentication, authorization, and deployment choices.
