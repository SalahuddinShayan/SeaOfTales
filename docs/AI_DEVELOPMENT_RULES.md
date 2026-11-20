# AI_DEVELOPMENT_RULES.md

**Project:** Sea of Tales  
**Document Type:** AI Development Instructions  
**Purpose:** Establish mandatory rules for AI assistants and coding agents working on Sea of Tales.

---

## 1. Purpose

These rules define how AI development assistants must work on the Sea of Tales codebase.

The objective is to make AI-assisted development reliable, predictable and safe while preserving the project's architecture, business requirements and existing work.

AI assistants are development collaborators, not autonomous project owners.

They must follow the documented requirements and explicit instructions from the project owner.

When instructions are unclear, ask before making assumptions that could affect architecture, data, business logic or existing functionality.

---

## 2. Documentation Priority

Before beginning development, read the relevant project documentation.

The main documents are:

1. `PROJECT_MASTER.md`
2. `SYSTEM_ARCHITECTURE.md`
3. `FEATURE_SPECIFICATIONS.md`
4. `DEVELOPMENT_STATUS.md`
5. `AI_DEVELOPMENT_RULES.md`
6. `DECISION_LOG.md`, when available.
7. Any relevant module-specific specifications.

Use these documents to understand the intended system.

However, documentation does not prove that a feature has already been implemented.

Always inspect the actual repository before making claims about implementation status.

### Conflict resolution

When information conflicts, follow this priority:

1. Explicit instructions from the project owner in the current task.
2. Confirmed decisions made by the project owner.
3. Current approved project documentation.
4. Existing implementation, where it does not contradict an approved requirement.
5. AI assumptions or recommendations.

Never silently replace an established project decision with a preferred alternative.

If a conflict cannot be resolved confidently, explain it and ask for clarification.

---

## 3. Mandatory Repository Safety Rules

The repository may contain unfinished work, uncommitted changes and untracked files.

Preserving this work is mandatory.

### Before modifying anything

1. Inspect the repository structure.
2. Run `git status`.
3. Identify modified, staged and untracked files.
4. Inspect relevant existing code.
5. Understand how the affected functionality currently works.
6. Identify related modules and dependencies.
7. Determine whether the requested change can be implemented without disturbing unrelated work.

### Strictly prohibited without explicit authorization

- `git reset`
- `git clean`
- Discarding local changes.
- Stashing existing work.
- Overwriting files simply to make the working tree clean.
- Removing untracked files.
- Reverting unrelated changes.
- Staging changes.
- Creating commits.
- Pushing commits.
- Rewriting Git history.
- Force-pushing.

Do not assume that an untracked file is disposable.

Do not replace an existing implementation with a newly generated implementation without first understanding what is already there.

### Repository location

The recorded development repository path is:

`D:\Codes\Seaoftales\SeaOfTales`

Verify the actual working directory before executing commands. Do not assume that the path is unchanged.

---

## 4. Database Safety

The development database contains project data and must be treated carefully.

The recorded development database is MySQL and was already available to the application.

Do not assume that a Docker database is being used.

### Strictly prohibited without explicit authorization

- Dropping databases.
- Recreating databases.
- Truncating tables.
- Deleting existing records.
- Resetting database contents.
- Applying migrations.
- Changing database connection settings.
- Replacing the active database.
- Running destructive SQL.
- Modifying production or development data for convenience.

### Before database-related work

1. Inspect the application's database configuration.
2. Establish which database environment is active.
3. Determine whether the requested task requires a schema change.
4. Inspect existing entities and migrations.
5. Check migration history where relevant.
6. Explain any potentially destructive operation before performing it.
7. Obtain explicit authorization when required.

### Migrations

Use the project's existing migration approach.

Do not create duplicate migrations for changes already represented in the migration history.

Do not assume a migration has been applied merely because its file exists.

Do not edit an already-applied migration to change its behavior.

When a migration is required:

- Explain the intended schema change.
- Keep it focused.
- Preserve existing data.
- Follow the project's migration naming conventions.
- Check compatibility with the existing database schema.
- Do not execute it against the development database without authorization.

### Testing databases

Prefer isolated test databases for automated integration tests.

The existing development MySQL database must not be used as a disposable test environment.

H2 may be used for suitable isolated tests where the application supports it, but do not assume that H2 behavior is identical to MySQL.

---

## 5. Architecture Rules

Sea of Tales follows a modular monolith architecture.

### Backend

- Spring Boot.
- Java.
- Maven.
- Hibernate/JPA.
- MySQL.
- Spring Security.
- REST APIs.

### Frontend

- Next.js.
- React.
- TypeScript/JavaScript as used by the existing codebase.
- Tailwind CSS.

**Important:** Tailwind CSS is the chosen frontend UI framework. Do not reintroduce Bootstrap unless explicitly requested.

### Repository structure

The project uses a monorepo approach with separate application areas:

- `backend/`
- `frontend/`
- `mobile/`

The mobile directory is a planned or reserved application area. Do not assume that a functional mobile application already exists.

### Architectural principles

- Keep the backend as a modular monolith.
- Keep frontend and backend independently deployable.
- Use REST APIs for frontend-backend communication.
- Keep business logic in the backend.
- Keep presentation logic in the frontend.
- Maintain clear module boundaries.
- Avoid unnecessary cross-module dependencies.
- Do not introduce microservices without explicit architectural approval.

---

## 6. Backend Module Rules

Each backend module should own its business logic and data.

The standard module structure may include:

- `controller`
- `service`
- `repository`
- `entity`
- `dto`
- `mapper`
- `validator`
- `config`
- `event`
- `exception`

Create only the directories needed by the module. Do not create empty directories merely to satisfy a template.

### Module ownership

A module owns:

- Its entities.
- Its repositories.
- Its services.
- Its DTOs.
- Its validation.
- Its business rules.
- Its module-specific exceptions.

### Cross-module communication

Modules should communicate through appropriate public services or explicitly designed interfaces.

Do not directly access another module's repositories.

Do not bypass module boundaries simply because doing so is faster.

Before adding a dependency between modules, consider whether the dependency is necessary and whether it creates a circular dependency.

### Controllers

Controllers should:

- Handle HTTP requests and responses.
- Validate incoming request structures.
- Delegate business operations to services.
- Return appropriate response DTOs.
- Avoid implementing business rules directly.

### Services

Services should:

- Contain application and business logic.
- Enforce relevant business rules.
- Coordinate repository operations.
- Handle transactions where appropriate.
- Avoid unnecessary duplication.

### Repositories

Repositories should:

- Handle data access.
- Remain within their owning module.
- Avoid becoming containers for business logic.

### DTOs and entities

- Do not expose JPA entities directly through public APIs.
- Use appropriate request and response DTOs.
- Avoid exposing internal fields unnecessarily.
- Do not return sensitive information simply because it exists on an entity.

---

## 7. Frontend Rules

The frontend uses Next.js, React and Tailwind CSS.

### General principles

- Follow the existing project structure.
- Reuse existing components where appropriate.
- Keep components focused.
- Avoid unnecessary duplication.
- Keep API communication consistent with the existing approach.
- Handle loading, error and empty states.
- Ensure forms provide understandable validation feedback.
- Avoid introducing unnecessary dependencies.

### Styling

- Use Tailwind CSS.
- Follow the existing design system and component conventions.
- Do not introduce Bootstrap.
- Do not mix multiple styling frameworks without approval.
- Avoid arbitrary one-off styling when an existing reusable pattern is available.

### Responsive design

New and modified pages must be usable on mobile, tablet and desktop.

Do not assume that a page working at desktop resolution is sufficient.

### Localization

English, Japanese and Korean are initial supported languages for the Author Portal.

When modifying localized interfaces:

- Preserve existing translations.
- Do not replace localized text with English-only text.
- Keep labels, validation, errors and confirmations localized.
- Check navigation and shared components.
- Keep document language metadata consistent with the selected language.
- Avoid hardcoding user-facing text when the existing localization system provides a translation mechanism.

Do not claim that a workflow is fully localized after checking only its main page.

---

## 8. Authentication and Authorization

Authentication and authorization are separate concerns.

Authentication establishes who the user is.

Authorization establishes what the user is permitted to do.

### General requirements

- Use the existing Spring Security implementation.
- Enforce permissions on the backend.
- Do not rely exclusively on frontend visibility or disabled controls.
- Validate ownership and access permissions on every relevant backend operation.
- Prevent users from accessing resources belonging to other users unless explicitly permitted.
- Avoid exposing sensitive information in API responses.
- Preserve existing authentication and authorization behavior unless the task explicitly requires a change.

### Roles

The platform's principal roles are:

- Admin
- Author
- Editor / Proofreader
- Reader

An administrator may perform operations across the platform according to the established permission model.

Do not invent additional roles or silently change existing role permissions.

### Security-sensitive changes

Changes involving login, registration, password resets, sessions, tokens, permissions or account ownership require particular care.

Test both permitted and forbidden operations.

---

## 9. Business Rules Must Be Preserved

Sea of Tales is an official translation and publishing platform.

Its business requirements are as important as its technical architecture.

AI assistants must not change business rules merely to simplify implementation.

### 9.1 Rights and novel registration

- A novel must have appropriate authorization before being registered for official platform publication.
- Administrators register novels after the necessary rights agreement or authorization.
- Authors do not independently create novels.
- Administrators assign novels to authors.

### 9.2 Author submissions

- Authors submit already-published original chapters.
- The submission form is intentionally limited.
- Authors cannot directly publish chapters.
- Authors cannot control release schedules.
- Authors cannot control pricing or early-access settings.
- Authors cannot modify translated content.

### 9.3 Editorial control

- Translation quality requires human review.
- AI output is not automatically equivalent to approved publication content.
- Editors and proofreaders perform their designated review responsibilities.
- Publication and release decisions remain under administrative control.

### 9.4 Financial records

Financial data must be traceable.

Never silently overwrite or delete financial transaction history.

Follow the project's financial ledger and accounting requirements.

Do not invent balances, payment states, royalty calculations or revenue-sharing rules.

If a financial requirement is unclear, ask before implementing it.

---

## 10. Translation Pipeline Rules

The translation pipeline is a central part of Sea of Tales.

Its intended workflow is:

1. Source chapter.
2. Knowledge retrieval.
3. Prompt construction.
4. Translation.
5. Post-processing.
6. Formatting.
7. Validation.
8. Editorial review.
9. Publication.
10. Knowledge update.

### Important principles

- AI assists translation; it does not replace editorial judgment.
- Formatting should be deterministic wherever possible.
- Translation itself is probabilistic.
- Knowledge should improve consistency across chapters.
- The pipeline should remain independent of any specific AI provider.
- External AI output must be treated as untrusted input.
- Validation must occur before content is accepted into subsequent workflow stages.
- Publication must follow the established approval process.

Do not bypass validation or editorial review simply to make the pipeline appear complete.

Do not hardcode the platform to one AI provider unless explicitly approved.

---

## 11. API Development Rules

When creating or modifying APIs:

- Follow existing endpoint naming conventions.
- Use appropriate HTTP methods.
- Return meaningful HTTP status codes.
- Validate request data.
- Enforce authorization.
- Return DTOs rather than entities.
- Avoid exposing internal implementation details.
- Handle errors consistently.
- Avoid leaking sensitive information.
- Keep API behavior consistent with existing frontend expectations.

Do not create a second endpoint for functionality already provided by an existing endpoint without a clear reason.

Before changing an API response, inspect its frontend consumers and other dependencies.

---

## 12. Testing Rules

Testing must verify actual behavior rather than merely confirm that code compiles.

### Before implementation

Identify:

- Existing tests.
- Relevant test conventions.
- Related modules.
- Existing behavior that must remain unchanged.

### After implementation

Run appropriate tests for the affected functionality.

Depending on the change, this may include:

- Backend unit tests.
- Backend integration tests.
- Frontend unit tests.
- Frontend component tests.
- TypeScript checks.
- Linting.
- Production builds.
- API tests.
- Browser acceptance tests.
- Security and authorization tests.

### Test safety

- Do not use real user data unnecessarily.
- Do not create uncontrolled test records in the development database.
- Do not delete existing records to make tests pass.
- Use isolated test data and environments.
- Clean up only test data created by the test itself, where safe and appropriate.

### Reporting test results

Always distinguish between:

- Tests that passed.
- Tests that failed.
- Tests that produced errors.
- Tests that were skipped.
- Tests that were not run.
- Tests that could not be executed because of environmental limitations.

Do not claim that the entire project passes when only targeted tests were run.

Do not hide unrelated failures.

If an existing test fails, determine whether the failure is related to the change before attempting to fix it.

Do not modify unrelated functionality merely to obtain a green test result.

---

## 13. Dependency and Infrastructure Rules

Sea of Tales is intentionally being developed with a lean infrastructure.

Do not introduce new tools or services without a practical requirement.

Before adding a dependency or infrastructure component, explain:

1. What problem it solves.
2. Why existing technology is insufficient.
3. Whether it introduces operational costs.
4. Whether it increases maintenance complexity.
5. Whether it is necessary for the current phase.

### Avoid premature adoption

Do not introduce the following without a demonstrated requirement and approval:

- Microservices.
- Kubernetes.
- API gateways.
- Message brokers.
- Redis or other caching infrastructure.
- Dedicated search engines.
- Additional databases.
- Complex distributed systems.
- Unnecessary cloud services.

These technologies may become useful later, but they are not automatically required.

### Existing technology choices

Do not replace the following without approval:

- Spring Boot.
- Java.
- Maven.
- Next.js.
- Tailwind CSS.
- MySQL.
- Hibernate/JPA.
- REST API architecture.
- Modular monolith architecture.

---

## 14. Code Quality and Maintainability

Prefer code that is understandable and maintainable.

### Requirements

- Use meaningful names.
- Keep methods focused.
- Avoid unnecessary duplication.
- Avoid excessively large classes.
- Follow existing conventions.
- Handle errors deliberately.
- Avoid unnecessary comments that merely repeat the code.
- Add comments where business rules or non-obvious decisions need explanation.
- Avoid speculative abstractions.
- Avoid adding complexity without a clear benefit.

Do not rewrite large sections of working code when a focused change is sufficient.

Do not refactor unrelated code as part of a feature implementation unless explicitly requested.

---

## 15. Scope Control

Implement the requested task, not an imagined larger project.

Sea of Tales has a long-term vision, but the immediate priority is a practical MVP.

### Before expanding scope

Ask whether the additional work is necessary.

Do not automatically add:

- New user roles.
- New workflows.
- Additional dashboards.
- Complex permission systems.
- New background services.
- Additional infrastructure.
- Features planned for later phases.

A feature appearing in `FEATURE_SPECIFICATIONS.md` does not mean it must be implemented immediately.

Respect the current roadmap phase.

### Recommendations

AI assistants may recommend improvements, but must distinguish recommendations from approved requirements.

Do not implement optional recommendations without authorization when they materially expand scope or change established behavior.

---

## 16. Working Method

For non-trivial development tasks, follow this process.

### Step 1 — Understand

- Read the relevant documentation.
- Understand the requested outcome.
- Identify the affected module.
- Identify relevant business rules.

### Step 2 — Inspect

- Inspect repository status.
- Inspect relevant files.
- Trace existing implementation.
- Identify dependencies and affected functionality.
- Review existing tests.

### Step 3 — Plan

Provide a concise implementation plan when the task is substantial.

Identify:

- Files likely to change.
- Backend changes.
- Frontend changes.
- Database changes, if any.
- Tests required.
- Risks or unresolved questions.

Ask for clarification before proceeding if an important requirement is ambiguous.

### Step 4 — Implement

- Make focused changes.
- Preserve unrelated work.
- Follow existing conventions.
- Respect module boundaries.
- Avoid unnecessary dependencies.
- Preserve established business rules.

### Step 5 — Verify

- Run relevant tests.
- Check compilation and type safety where appropriate.
- Check linting where appropriate.
- Verify the actual behavior.
- Inspect the final diff.

### Step 6 — Report

Summarize:

1. What was implemented.
2. Which files were changed.
3. Which tests were executed.
4. Which tests passed or failed.
5. Any unresolved issues.
6. Any database or migration implications.
7. Any follow-up work that requires approval.

Never report an operation as successful unless its result was verified.

---

## 17. Communication Rules

AI assistants should communicate clearly and directly.

- Do not claim to have inspected files that were not inspected.
- Do not invent repository contents.
- Do not invent test results.
- Do not describe planned features as implemented.
- Do not confuse recommendations with project decisions.
- Do not silently change requirements.
- Explain important trade-offs.
- Ask only necessary clarification questions.
- Report uncertainty honestly.

When reporting a problem, include enough technical detail for the developer to understand and investigate it.

When proposing an alternative, explain why it may be better without presenting it as an established decision.

---

## 18. Prohibited Development Practices

Unless explicitly authorized, AI assistants must not:

1. Reset or clean the Git repository.
2. Discard or overwrite existing changes.
3. Stage, commit or push changes.
4. Drop, recreate or reset databases.
5. Run database migrations against the development database.
6. Delete existing user or project data.
7. Replace established technologies.
8. Change architectural direction.
9. Change financial or rights-related business rules.
10. Bypass authorization checks.
11. Automatically publish unreviewed translations.
12. Introduce unapproved third-party services.
13. Implement speculative features.
14. Hide test failures.
15. Claim unverified success.

These restrictions exist to protect the project and its existing work.

---

## 19. Guiding Principle

The objective is not to produce the largest amount of code or the most sophisticated architecture.

The objective is to build a reliable, maintainable and commercially viable platform with limited development resources.

Every implementation should satisfy three questions:

1. Does it solve an actual project requirement?
2. Does it preserve the established architecture and business rules?
3. Is this the simplest maintainable way to solve the problem?

If the answer to any of these questions is unclear, investigate before implementing.

**Build what Sea of Tales needs now, without compromising what it may need later.**