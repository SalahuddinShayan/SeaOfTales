# DEVELOPMENT_STATUS.md

**Project:** Sea of Tales  
**Document Type:** Development Status and Handover  
**Status:** Phase 2 — In Progress  
**Last Consolidated:** 20 November 2026

---

## 1. Current Project Status

Sea of Tales is being developed as an official web novel translation and publishing platform.

Development follows the four-phase roadmap:

| Phase | Name | Status |
|---|---|---|
| Phase 1 | Translation Foundation | Complete |
| Phase 2 | Platform Development | In Progress |
| Phase 3 | Business and Launch | Not Started |
| Phase 4 | Monetization, Automation and Growth | Not Started |

The current development focus is Phase 2, particularly the Author Portal and its supporting functionality.

The immediate objective is to build a functional platform that can support readers, authors, editors and administrators before investing in production infrastructure or expanding monetization.

---

## 2. Phase 1 — Translation Foundation

**Status: COMPLETE**

Phase 1 established the internal translation management workflow.

The original objective was to create a repeatable process for transforming raw source chapters into reviewed, formatted and publishable translated chapters.

The workflow was designed around:

1. Source chapter submission.
2. Novel-specific knowledge retrieval.
3. Translation instruction preparation.
4. Prompt construction.
5. External AI-assisted translation.
6. Translation response processing.
7. Formatting and validation.
8. Terminology and consistency review.
9. Editorial review.
10. Final translation preparation.
11. Knowledge updates.

### Important implementation decision

The initial translation system was designed to work without direct AI API integration.

External AI tools could be used manually, while the platform handled the surrounding translation-management process.

This approach allowed the translation workflow to be established independently of any particular AI provider.

Direct AI API integration is planned for a later phase.

---

## 3. Phase 2 — Platform Development

**Status: IN PROGRESS**

Phase 2 focuses on turning the internal translation foundation into a usable web platform.

The intended platform includes:

- Public website and novel catalogue.
- Reader registration and authentication.
- Reader profiles and libraries.
- Chapter reading and access control.
- Comments and reader engagement.
- Author Portal.
- Editorial Portal.
- Administration Portal.
- Role-based permissions.
- Platform currency and early-access functionality.
- Essential SEO, security and performance improvements.

Not every planned module needs to be fully developed before the platform can become usable.

The priority is a practical MVP that supports the essential publishing and reading workflows.

---

## 4. Author Portal — Current Development Focus

The Author Portal is the primary Phase 2 implementation focus documented in this handover.

Its purpose is to allow contracted authors to submit already-published source chapters for translation and publication through Sea of Tales.

### 4.1 Author responsibilities

Authors can:

- Log in to their accounts.
- View novels assigned to them.
- Submit source chapters for assigned novels.
- Provide the original chapter title.
- Provide the chapter number.
- Paste the original chapter content.
- Optionally provide a source URL.
- Optionally provide translation instructions.
- View submission progress and chapter status.
- Read relevant chapter-level instructions.

### 4.2 Submission fields

The submission form is intentionally limited to:

1. Assigned novel.
2. Chapter number.
3. Original chapter title.
4. Original chapter content.
5. Optional translation instructions.

The source URL is an optional supplementary field where supported by the implemented form.

### 4.3 Important business rules

The following decisions are intentional and should not be changed without explicit approval.

- Authors are not the original publishers or rights holders by default.
- An administrator registers a novel only after the required rights agreement or authorization has been obtained.
- Administrators assign novels to authors.
- Authors cannot create novels themselves.
- Authors submit chapters that have already been published in their original language.
- The Author Portal is not an online manuscript editor.
- Authors cannot directly edit submitted original chapters.
- Authors cannot edit translated chapters.
- Authors cannot publish or release chapters.
- Authors cannot schedule releases.
- Authors cannot control chapter pricing or early-access settings.
- Authors cannot manage other authors.
- Release policies and publication timing remain under administrative control.
- Chapter-level instructions provide a way to communicate relevant feedback.
- Direct author-editor communication can use email initially. An internal private messaging system is not currently planned.

### 4.4 Localization requirements

The Author Portal must be usable by authors who do not understand English.

The initial supported languages are:

- English
- Japanese
- Korean

The language selected for an author's account should determine the appropriate portal interface.

Localization must cover the complete author workflow, not merely the main dashboard and submission form.

This includes:

- Navigation.
- Page headings.
- Form labels.
- Validation messages.
- Confirmation messages.
- Status labels.
- Empty states.
- Error messages.
- Shared interface elements.

The interface language and document language metadata should remain consistent.

---

## 5. Author Portal Implementation and Testing

The latest recorded implementation and acceptance testing covered the Korean and Japanese author workflows.

### 5.1 Backend and frontend validation

The recorded targeted test results were:

| Area | Recorded Result |
|---|---|
| Author Portal backend targeted tests | 12 passed |
| Frontend tests | 47 passed |
| Frontend lint | Passed |
| Frontend TypeScript checks | Passed |

These results refer to the targeted tests recorded during Author Portal development, not necessarily the current state of the entire repository.

### 5.2 Browser acceptance testing

The browser acceptance testing covered:

- Login and navigation.
- Author dashboard.
- Assigned novel visibility.
- Chapter submission.
- Required-field validation.
- Chapter-number validation.
- Duplicate chapter submission.
- Chapter content length restrictions.
- Translation instruction restrictions.
- Korean localization.
- Japanese localization.
- Document language metadata.
- API response privacy.
- Mobile viewport behavior.

The recorded follow-up fixes addressed the major issues identified during the initial browser test.

The final recorded acceptance checks included:

- Invalid chapter numbers rejected.
- Duplicate chapter submissions rejected with HTTP 409.
- Maximum chapter content length enforced.
- Translation instruction length restrictions enforced.
- Sensitive chapter content and instructions excluded from the author progress API.
- Korean and Japanese localization checked.
- Document language metadata checked.
- A frontend title-rendering issue involving literal HTML tags addressed.

The latest recorded state indicates that these follow-up checks passed.

### 5.3 Full Maven test suite

The recorded full Maven test run produced:

| Result | Count |
|---|---:|
| Passed | 142 |
| Failures | 0 |
| Errors | 8 |
| Skipped | 1 |

All eight recorded errors occurred in `WalletAccountingIntegrationTest`.

The reported error was:

`Administrators cannot credit their own wallet.`

The wallet functionality was not part of the Author Portal changes being tested.

This should be treated as an outstanding test-suite issue requiring investigation, not as an Author Portal failure or a confirmed regression.

The current repository should be checked before deciding whether this issue remains unresolved.

---

## 6. Other Recorded Development Issues

The following issues were identified during earlier development and should be verified against the current repository before being treated as outstanding.

### 6.1 Frontend production build

A previous `npm run build` attempt failed on the `/reset-password` page.

The reported problem involved `useSearchParams` requiring a Suspense boundary.

This was an existing frontend build issue at the time of testing.

It should be checked again before production deployment.

### 6.2 Database migration

The Author Portal work introduced a database constraint to prevent duplicate chapter numbers within the same novel.

The relevant implementation included:

- A unique constraint on the novel and chapter number combination.
- A Flyway migration named `V5__Enforce_unique_chapter_number_per_novel.sql`.
- Duplicate chapter handling through `DuplicateChapterException`.

The migration was statically checked during development.

**Important:** The recorded development status does not confirm that this migration was applied to the development MySQL database.

Do not assume that the database schema has been updated merely because the migration file exists.

Inspect the current migration files and database migration history before making any database changes.

### 6.3 Repository state

Earlier repository inspection identified substantial uncommitted and untracked work.

The affected areas included:

- Purchases.
- Wallet.
- Gifts.
- Comments.
- Profiles.
- Frontend changes.
- Database migrations.

The repository must be inspected before further development.

Do not assume that the working tree is clean or that all existing work has been committed.

---

## 7. Development Environment

The recorded development environment includes:

| Component | Technology |
|---|---|
| IDE | Visual Studio Code |
| Backend | Spring Boot |
| Backend language | Java |
| Build tool | Maven |
| Frontend | Next.js |
| Frontend language | TypeScript / JavaScript |
| UI framework | Tailwind CSS |
| Database | MySQL |
| ORM | Hibernate / JPA |
| Frontend package manager | npm |
| Source control | Git |
| Containerization | Docker |

### Important database and Docker notes

The development MySQL database was already running and available to the application.

Docker Desktop's daemon was unavailable during an earlier repository audit.

Do not assume that Docker is currently running.

Do not replace the existing development MySQL setup with a new Docker database simply to run tests.

Before running database-related commands, establish which database and environment the application is actually using.

---

## 8. Phase 3 — Business and Launch

**Status: NOT STARTED**

Phase 3 focuses on preparing Sea of Tales for actual commercial operation.

Planned work includes:

### Business and legal preparation

- Business registration.
- Payment-receiving arrangements.
- Operational business identity.
- Business email.
- Author agreements.
- Publisher and rights-holder outreach.
- Copyright and licensing arrangements.

### Content acquisition

- Contacting authors, publishers and rights holders.
- Negotiating translation and publication permissions.
- Building the initial licensed catalogue.
- An initial target of approximately ten novels.

### Technical launch preparation

- Production VPS setup.
- Domain and SSL configuration.
- Production deployment.
- CI/CD.
- Production configuration and secrets management.
- Database backup and recovery.
- Monitoring.
- Object storage where required.
- Production testing and launch readiness.

### AI integration

Direct GPT API integration is planned as part of the detailed Phase 3 roadmap.

The integration should reuse the existing translation pipeline, including its parsing, formatting and validation components.

The translation workflow must remain independent of the specific AI provider.

---

## 9. Phase 4 — Monetization, Automation and Growth

**Status: NOT STARTED**

Phase 4 focuses on expanding monetization, retention and automation after the platform is operational.

Planned features include:

- Advertising integration.
- Advertisement placement and display management.
- Rolling advertisement restrictions or ad walls.
- Reader badges.
- Membership subscriptions.
- Additional reader engagement features.
- Further translation automation.
- Improvements to AI-assisted workflows.
- Additional monetization and retention mechanisms.

The initial GPT API integration is placed in Phase 3 in the detailed roadmap. Further automation and improvements can continue in Phase 4.

Memberships and advertising should not distract from the essential Phase 2 publishing and reading workflows.

---

## 10. Current Priorities

The immediate development priorities are:

1. Verify the current repository state and existing implementation.
2. Confirm the Author Portal's final status against the actual codebase.
3. Resolve or document outstanding test-suite issues.
4. Verify the database migration state without applying unapproved changes.
5. Continue Phase 2 development according to the agreed feature priorities.
6. Ensure that the core reader, author, editor and administrator workflows work together.
7. Prepare essential public pages and platform functionality.

The exact next implementation task should be selected after reviewing the current repository and the existing development plan.

Do not invent a new task or begin implementing an unapproved feature merely because it appears in the long-term roadmap.

---

## 11. Important Development Constraints

The following constraints apply to all future development work.

### 11.1 Protect existing work

- Never assume the repository is clean.
- Inspect `git status` before modifying files.
- Preserve all existing uncommitted and untracked work.
- Do not reset, stash, discard or overwrite existing changes.
- Do not stage, commit or push changes without explicit authorization.

### 11.2 Protect the development database

- Do not run migrations without authorization.
- Do not reset or recreate the development database.
- Do not delete or overwrite existing development data.
- Do not silently change database configuration.
- Prefer isolated test databases for automated tests.
- Verify the active database configuration before executing database operations.

### 11.3 Keep development practical

Sea of Tales is being developed primarily by one developer with limited resources.

Therefore:

- Prioritize working functionality.
- Avoid premature abstractions.
- Avoid unnecessary infrastructure.
- Do not introduce microservices without a demonstrated need.
- Do not introduce additional databases without a demonstrated need.
- Avoid implementing speculative features.
- Prefer the simplest maintainable solution that satisfies the actual requirement.

### 11.4 Preserve architectural decisions

- Maintain the modular monolith architecture.
- Keep frontend and backend independently deployable.
- Preserve module ownership and boundaries.
- Avoid direct access to another module's repositories.
- Keep business rules in the appropriate backend modules.
- Use REST APIs for frontend-backend communication.
- Keep AI provider integration replaceable.

---

## 12. Handover Notes for AI Development Assistants

Any AI assistant continuing Sea of Tales development must:

1. Read `PROJECT_MASTER.md`.
2. Read `SYSTEM_ARCHITECTURE.md`.
3. Read `FEATURE_SPECIFICATIONS.md`.
4. Read this document.
5. Read `AI_DEVELOPMENT_RULES.md` before modifying code, once available.
6. Inspect the actual repository before making assumptions about implementation status.
7. Identify existing changes before modifying files.
8. Ask for clarification when requirements or business rules are ambiguous.
9. Avoid implementing features that have not been approved.
10. Report exactly which files were changed and which tests were executed.
11. Distinguish between verified results, assumptions and unresolved issues.
12. Never claim that a migration, deployment, test or other operation succeeded unless it was actually verified.

The documentation describes the intended architecture and recorded development history. The current repository and explicit project decisions take precedence when determining the actual implementation state.

---

## 13. Status Summary

| Area | Recorded Status |
|---|---|
| Translation Foundation | Complete |
| Translation Management Workflow | Established |
| AI API Integration | Planned for Phase 3 |
| Public Platform | Phase 2 |
| Author Portal | Implemented and tested; verify current repository |
| Korean Author Localization | Tested |
| Japanese Author Localization | Tested |
| Editorial Portal | Planned |
| Administration Portal | Planned / ongoing platform scope |
| Reader Experience | Phase 2 |
| Comments and Engagement | Phase 2 |
| Platform Currency | Phase 2 |
| Early Access | Phase 2 |
| Business Registration | Phase 3 |
| Rights and Licensing | Phase 3 |
| Initial Licensed Catalogue | Phase 3 |
| Production Infrastructure | Phase 3 |
| Advertising | Phase 4 |
| Memberships | Phase 4 |

**Overall status:** Phase 1 is complete. Phase 2 is in progress. The immediate focus is completing and stabilizing the platform's essential workflows before moving into business launch and monetization.