# TeamFlow — Final Project Documentation Plan

**Documentation version:** 0.1  
**Status:** Planned deliverables  
**Last updated:** 2026-11-01

This is the checklist for what should be present in the finished GitHub repository. The planning documents in this pack are not a substitute for the final implementation evidence: diagrams, APIs, screenshots, commands, and deployment URLs must be updated to match the actual code.

## 1. Repository-level documentation

- [ ] `README.md` — concise project overview, features, tech stack, screenshots, live demo URL, local setup, test commands, and links to deeper docs.
- [ ] `LICENSE` — choose an appropriate license before publishing as open source; do not assume a license.
- [ ] `.gitignore` — exclude build outputs, IDE files, local environment files, secrets, and generated artifacts.
- [ ] `.env.example` — variable names and safe placeholder values only; no actual secrets.
- [ ] `CONTRIBUTING.md` — optional for a solo project, useful if inviting contributors.
- [ ] `CHANGELOG.md` or GitHub Releases — summarize meaningful version changes.

## 2. Product and design documentation

- [ ] Project description and problem statement.
- [ ] Goals, non-goals, scope, user roles, and user stories.
- [ ] Functional and non-functional requirements.
- [ ] Business rules and acceptance criteria.
- [ ] System architecture diagram and request lifecycle explanation.
- [ ] Database ER diagram with relationship explanations.
- [ ] Explanation of the bidirectional many-to-many mapping, owning side, inverse side, and join table.
- [ ] Allocation workflow diagram, including draft, review, confirmation, validation, transaction, and failure behavior.
- [ ] Security design: sessions, roles, password hashing, CSRF, logout, and protected endpoints.

## 3. Developer documentation

- [ ] Prerequisites and supported Java/Node/PostgreSQL versions.
- [ ] Step-by-step local setup.
- [ ] Database creation and migration instructions.
- [ ] Environment variable reference.
- [ ] How to run backend and frontend independently.
- [ ] How to run all automated tests.
- [ ] Postman collection or OpenAPI/Swagger documentation.
- [ ] API endpoint reference with sample request/response and relevant status codes.
- [ ] Troubleshooting section for common setup/runtime issues.

## 4. Quality and verification documentation

- [ ] Test strategy and test layers.
- [ ] Summary of unit, repository, integration, security, and frontend tests actually implemented.
- [ ] Evidence that allocation edge cases are tested.
- [ ] Known limitations and deferred features.
- [ ] Accessibility/responsive design checks, if performed.

## 5. Deployment and demonstration documentation

- [ ] Deployment architecture and hosting choices.
- [ ] Production environment-variable configuration (names only).
- [ ] Database migration and backup considerations.
- [ ] Live frontend/API URL(s).
- [ ] Deployment and smoke-test checklist.
- [ ] Screenshots of login, admin dashboard, employee management, project management, allocation review, and employee project view.
- [ ] Short demonstration video showing a complete admin and employee journey.

## 6. Final release review

- [ ] Every first-release acceptance criterion in `PROJECT_BRIEF.md` is verified or explicitly deferred with a reason.
- [ ] `BUILD_TRACKER.md` has no unacknowledged blockers.
- [ ] README instructions have been tested on a clean environment or by a second person where possible.
- [ ] No secrets, real passwords, private employee data, or production database dumps are committed.
- [ ] The deployed version corresponds to a recorded Git commit or release tag.
- [ ] The project owner can explain the architecture and key implementation decisions without relying on the README alone.
