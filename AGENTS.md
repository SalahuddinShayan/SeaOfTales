# Sea of Tales — Agent Instructions

This file is the common instruction entry point for every AI coding agent working on the Sea of Tales repository, including Codex, GitHub Copilot and other development agents.

All agents must follow these instructions regardless of the tools, models or development environments they use.

## 1. Before Starting Any Task

Before modifying anything in this repository:

1. Read this `AGENTS.md` completely.
2. Read the relevant project documentation from `docs/`.
3. Inspect the actual repository structure and the relevant source files.
4. Check the current implementation before assuming that a feature is missing, incomplete or implemented differently.
5. Check the existing Git status and preserve all existing user changes.
6. Identify the scope of the requested task and avoid unrelated modifications.

### Required project documentation

The following documents are the primary references for the project:

| Document | Purpose |
|---|---|
| `docs/PROJECT_MASTER.md` | Overall project vision, goals, scope and direction |
| `docs/SYSTEM_ARCHITECTURE.md` | Technical architecture and technology choices |
| `docs/FEATURE_SPECIFICATIONS.md` | Functional requirements and feature behavior |
| `docs/AI_DEVELOPMENT_RULES.md` | Development constraints and AI-specific rules |
| `docs/DECISION_LOG.md` | Established decisions and their history |
| `docs/DEVELOPMENT_STATUS.md` | Verified implementation progress and outstanding issues |
| `docs/NEXT_TASK.md` | Current development priorities and next planned work |

Read all seven documents when beginning a new development session or when the task could affect multiple parts of the project.

For a narrow task, relevant documents may be sufficient, but never skip a document that could materially affect the implementation.

## 2. Project Principles

Sea of Tales is an independent, officially licensed novel translation and publishing platform.

It is being developed primarily by a solo developer with limited resources. Development must prioritize a practical, maintainable MVP rather than unnecessary complexity.

Follow these principles:

- Prefer straightforward solutions over speculative abstractions.
- Avoid premature optimization and unnecessary infrastructure.
- Do not introduce dependencies or services without a clear requirement.
- Preserve the established architecture unless a change is explicitly authorized.
- Keep the backend modular and maintainable.
- Keep frontend and backend responsibilities clearly separated.
- Prioritize functional correctness, security and maintainability.
- Do not implement features merely because they are common in other platforms. They must fit Sea of Tales' actual requirements.

## 3. Established Technology Stack

The established technology choices are:

**Backend**
- Java
- Spring Boot
- Maven
- Spring Security
- Hibernate / JPA
- MySQL
- REST APIs

**Frontend**
- Next.js
- React
- Tailwind CSS

**Repository structure**
- `backend/` — Spring Boot application
- `frontend/` — Next.js application
- `mobile/` — reserved mobile application structure

Do not replace Tailwind CSS with Bootstrap or introduce another UI framework without explicit authorization.

Do not replace the existing Spring Boot backend with Next.js API routes, mock APIs, Firebase or another backend architecture.

The frontend and backend must retain their established integration unless a change is explicitly approved.

The project uses a modular monolith approach for the backend. Do not introduce microservices without an explicit architectural decision.

## 4. Source of Truth and Decision Handling

Use the project documents according to their purpose:

- `PROJECT_MASTER.md` defines the overall project direction.
- `SYSTEM_ARCHITECTURE.md` defines the intended technical architecture.
- `FEATURE_SPECIFICATIONS.md` defines expected feature behavior.
- `AI_DEVELOPMENT_RULES.md` defines development constraints.
- `DECISION_LOG.md` records established decisions.
- `DEVELOPMENT_STATUS.md` records verified implementation status.
- `NEXT_TASK.md` identifies current development priorities.
- The actual repository establishes what code currently exists and how it is implemented.

The latest explicit instruction from the user takes precedence over older instructions and documentation.

Do not silently resolve conflicting requirements by guessing.

If documents disagree, identify the conflict, explain its implications and request clarification when necessary.

Do not treat an undocumented assumption, an existing implementation or an AI-generated suggestion as an approved architectural decision.

When the user explicitly changes an established decision, update the relevant documentation after implementing or confirming the change.

## 5. Repository Safety Rules

These rules are mandatory.

### Git and existing work

- Never discard, reset, overwrite, stash or clean existing user changes.
- Never assume uncommitted changes are disposable.
- Never stage, commit, push, merge or rebase without explicit authorization.
- Do not modify unrelated files merely to make the repository appear clean.
- Do not delete files or directories unless the task requires it and the user has authorized the change.
- Report pre-existing uncommitted and untracked files when they materially affect the task.

### Database and migrations

- Never run destructive SQL or delete database records without explicit authorization.
- Never reset, replace or recreate the development database.
- Never execute migrations without authorization.
- Do not assume Docker is available or replace the existing MySQL environment.
- Inspect migration scripts before recommending or executing them.
- Preserve existing data and database compatibility.

### Credentials and environment configuration

- Never expose passwords, API keys, tokens, private keys or other secrets in source code, logs, reports or documentation.
- Do not request production credentials merely to run a local development task.
- Use environment variables for sensitive configuration.
- Do not overwrite existing environment files.
- Do not commit real credentials or secret-bearing files.
- Preserve existing environment configuration unless a change is explicitly required.

### Dependencies and infrastructure

- Do not introduce unnecessary dependencies.
- Do not install, remove or upgrade major dependencies without a clear task requirement.
- Do not introduce cloud services, databases, queues, caches or infrastructure merely in anticipation of possible future requirements.
- Explain the reason and impact of infrastructure changes.

## 6. Implementation Rules

- Inspect existing code before modifying it.
- Follow established naming conventions, package structures and coding patterns.
- Reuse existing services, components and utilities where appropriate.
- Avoid duplicate implementations of existing functionality.
- Maintain existing API contracts unless the task requires an approved change.
- Preserve authorization checks and role-based access control.
- Validate user input on the backend; frontend validation alone is insufficient.
- Handle errors explicitly and consistently.
- Do not expose internal exceptions, sensitive data or implementation details to users.
- Do not use mock data or mock APIs as substitutes for real functionality unless the task explicitly requests a prototype or test fixture.
- Do not remove existing functionality to simplify a new implementation.
- Do not claim that a feature works merely because its UI has been implemented.

### Existing backend and frontend integration

The established application uses a Next.js frontend communicating with the Spring Boot backend.

Do not remove or bypass this integration.

In particular, do not introduce a catch-all Next.js API implementation that silently replaces the real backend with an in-memory mock.

Mock implementations must remain clearly identified as mocks and must never be mistaken for production functionality.

## 7. Sea of Tales Business and Feature Constraints

These established requirements must be respected when working on relevant features.

### Novel registration and rights

- Authors are contracted content contributors, not original publishers.
- The administrator registers novels after the necessary rights or contractual arrangements have been established.
- The administrator assigns novels to authors.
- Authors cannot independently create or publish novels through self-service registration.

### Author Portal

Authors submit already-published source chapters for assigned novels.

The submission form includes:
- Assigned novel
- Chapter number
- Original chapter title
- Raw source content
- Optional source URL
- Optional translation instructions

Do not turn this into an unrestricted manuscript editor or provide authors with publication/release controls.

Authors and editors do not independently determine release schedules or publication policies. Those remain under administrative control.

Author-facing workflows must account for Korean- and Japanese-speaking contributors, in addition to English.

### Editorial workflow

Human editorial review remains an important part of the translation and publication process.

Do not assume that AI-generated translations are automatically approved for publication.

Preserve the established distinction between authors, editors, administrators and readers.

For further details, consult `docs/FEATURE_SPECIFICATIONS.md`.

## 8. Testing and Verification

Every task must be verified to the extent reasonably possible.

- Run relevant tests after implementation.
- Run builds or static checks when appropriate.
- Test affected backend and frontend functionality where possible.
- Check for regressions in related functionality.
- Do not modify tests merely to make an implementation pass.
- Do not remove failing tests without authorization.
- Distinguish between tests that passed, failed, were skipped and could not be executed.
- Do not claim that something was tested if it was only inspected.
- Do not claim backend integration is working based solely on frontend tests.
- Report environment limitations that prevented verification.

If a test fails, investigate whether the failure is caused by the implementation, the existing environment or a pre-existing issue.

Do not hide unresolved failures.

## 9. Mandatory Documentation Updates After Tasks

After completing a meaningful development task, update the project documentation so the next agent can continue without reconstructing the entire conversation.

### DEVELOPMENT_STATUS.md

Update this document when implementation status changes.

Record:
- What was implemented.
- What was modified or created.
- What remains incomplete.
- Known issues and limitations.
- Tests and verification actually performed.
- Anything that could affect subsequent work.

Distinguish verified implementation from planned or partially implemented functionality.

### NEXT_TASK.md

Update this document when the current task changes development priorities.

It should identify:
- The next logical task.
- Relevant dependencies or prerequisites.
- Important outstanding issues.
- Any blockers.

Do not arbitrarily replace the development roadmap.

### DECISION_LOG.md

Update this document only when a new decision is explicitly approved or an existing decision is explicitly changed.

Record:
- The decision.
- Its reasoning.
- Its consequences.
- Any previous decision it supersedes.

Do not convert suggestions or assumptions into accepted decisions.

### Other documentation

Update `FEATURE_SPECIFICATIONS.md`, `SYSTEM_ARCHITECTURE.md` or `PROJECT_MASTER.md` when their respective requirements, architecture or project direction have actually changed.

Do not modify documentation simply to create activity.

Keep documentation consistent and avoid duplicating large amounts of information across multiple files.

## 10. Required Completion Report

At the end of every task, provide a concise report containing:

1. **Task summary** — what was accomplished.
2. **Files changed** — created, modified or deleted files.
3. **Implementation details** — important behavior or technical changes.
4. **Verification** — tests, builds and checks performed, with their actual results.
5. **Outstanding issues** — anything incomplete, unverified or blocked.
6. **Documentation updates** — which project documents were updated and why.
7. **Next task** — the next logical step, if applicable.

Never report a task as fully complete if important requirements remain unimplemented or unverified.

## 11. Scope Discipline

Only perform the task requested by the user.

Do not:
- Expand the task into unrelated refactoring.
- Change established architecture for convenience.
- Introduce additional features without approval.
- Make speculative improvements across unrelated modules.
- Rewrite existing documentation unnecessarily.
- Commit or push work automatically.
- Treat a successful build as proof of complete functional correctness.

If you discover an important problem outside the task scope, report it separately instead of silently expanding the task.

If the requested task cannot be completed safely without clarification, stop and explain what needs to be decided.

---

**Final rule:** Every agent must leave the repository in a state that another agent or developer can understand, verify and continue working on without relying on the previous agent's conversation history.