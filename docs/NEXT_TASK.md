# NEXT_TASK.md

**Project:** Sea of Tales  
**Document Type:** Development Checkpoint  
**Status:** Pending Repository Verification  
**Last Consolidated:** 20 November 2026

---

## 1. Purpose

This document establishes the starting point for the next development session.

It is intended to help the next AI coding assistant continue development without:

- Repeating completed work.
- Assuming outdated implementation status.
- Overwriting existing changes.
- Introducing unapproved features.
- Making unnecessary architectural changes.

The next task must be determined using the current repository state and the project owner's instructions.

**Do not assume that the next task is already known.**

---

## 2. Current Development Phase

Sea of Tales is currently in:

**Phase 2 — Platform Development**

Recorded roadmap status:

| Phase | Status |
|---|---|
| Phase 1 — Translation Foundation | Complete |
| Phase 2 — Platform Development | In Progress |
| Phase 3 — Business and Launch | Not Started |
| Phase 4 — Monetization, Automation and Growth | Not Started |

The immediate objective remains completing the essential platform workflows.

---

## 3. Last Recorded Development Focus

The latest documented implementation focus was the Author Portal MVP.

The Author Portal was designed to let contracted authors submit already-published source chapters for translation.

Its intended functionality includes:

- Author authentication.
- Assigned novel listing.
- Chapter submission.
- Submission validation.
- Submission progress.
- Localized Korean and Japanese interfaces.
- Chapter-level instructions.

### Recorded implementation rules

- Authors cannot create novels.
- Administrators register authorized novels and assign them to authors.
- Authors submit already-published source chapters.
- Authors cannot edit submitted original chapters.
- Authors cannot edit translations.
- Authors cannot publish or schedule releases.
- Authors cannot control chapter pricing or early-access settings.
- Administrators retain publication control.

Refer to `FEATURE_SPECIFICATIONS.md` and `DEVELOPMENT_STATUS.md` for the complete requirements and recorded testing history.

### Recorded testing status

The latest documented targeted testing reported:

- Backend targeted tests: 12 passed.
- Frontend tests: 47 passed.
- Frontend lint: passed.
- TypeScript checks: passed.
- Korean and Japanese localization checks: passed.
- Author Portal validation and privacy checks: passed.

The full Maven test suite previously reported eight errors in `WalletAccountingIntegrationTest`, with the message:

`Administrators cannot credit their own wallet.`

This was considered unrelated to the Author Portal changes.

These are historical results. Verify the current implementation and test results before relying on them.

---

## 4. First Task: Repository Audit

Before implementing anything, inspect the actual repository.

Recorded repository path:

`D:\Codes\Seaoftales\SeaOfTales`

Verify that this is still the correct working directory.

### 4.1 Git status

Inspect:

- Current branch.
- Modified tracked files.
- Staged files.
- Untracked files.
- Existing commits relevant to recent development.

Do not reset, stash, discard, overwrite, stage, commit or push anything.

Preserve all existing work.

### 4.2 Project structure

Inspect the current structure of:

- `backend/`
- `frontend/`
- `mobile/`
- Root-level configuration and documentation.

Identify the actual application entry points and module structure.

Do not assume that the repository structure matches older documentation exactly.

### 4.3 Author Portal verification

Inspect the current implementation and determine:

- Whether the Author Portal is complete.
- Whether its backend endpoints match the intended requirements.
- Whether frontend behavior matches the backend.
- Whether Korean and Japanese localization is complete.
- Whether validation and authorization are enforced server-side.
- Whether API responses expose only permitted information.
- Whether the existing tests still pass.

Do not rewrite working functionality merely because a different implementation is preferred.

### 4.4 Database and migrations

Inspect:

- Database configuration.
- Existing migration files.
- Migration history, where safely accessible.
- The chapter-number uniqueness constraint.
- Any pending schema changes.

The recorded migration:

`V5__Enforce_unique_chapter_number_per_novel.sql`

was not confirmed as applied to the development MySQL database.

Do not run migrations or modify the database without explicit authorization.

### 4.5 Existing test issues

Verify whether the following previously reported issues remain:

1. Eight `WalletAccountingIntegrationTest` errors involving administrator wallet credit restrictions.
2. The frontend production build issue involving `useSearchParams` on `/reset-password` and a missing Suspense boundary.

Do not assume these issues are still present.

Do not modify unrelated code just to make the test suite green.

---

## 5. Determine the Next Implementation Task

After the repository audit, compare the actual implementation against:

1. `PROJECT_MASTER.md`
2. `FEATURE_SPECIFICATIONS.md`
3. `DEVELOPMENT_STATUS.md`
4. `DECISION_LOG.md`

Identify:

- Completed features.
- Partially implemented features.
- Missing features.
- Broken or inconsistent functionality.
- Existing technical debt that blocks further development.
- Dependencies between unfinished features.

Then prepare a short development assessment.

The assessment should distinguish between:

- Confirmed implementation.
- Confirmed missing functionality.
- Existing defects.
- Unverified assumptions.
- Recommended next tasks.

Do not treat every feature in the specification as an immediate priority.

Prioritize the essential workflows required for a functional platform.

---

## 6. Suggested Areas to Evaluate

The following areas are part of Phase 2 and may need attention.

They are evaluation targets, not automatically approved tasks.

### Reader Experience

- Reader registration and authentication.
- Novel catalogue.
- Novel details.
- Chapter reader.
- Reading progress.
- Library and bookmarks.
- Chapter access restrictions.
- Reader profiles.

### Editorial Portal

- Assigned chapter visibility.
- Editorial workflow.
- Translation review.
- Proofreading.
- Chapter-level feedback.
- Review status management.

### Administration Portal

- User management.
- Role and permission management.
- Novel registration.
- Novel assignment.
- Chapter management.
- Publication and release control.
- Platform configuration.
- Moderation.

### Platform Currency and Early Access

- Wallet functionality.
- Coin transactions.
- Chapter access.
- Purchase history.
- Early-access configuration.
- Transaction traceability.

### Reader Engagement

- Comments.
- Reactions.
- Notifications.
- Reader activity.

### Public Website

- Home.
- Novel catalogue.
- Novel details.
- Chapter reader.
- About.
- Contact.
- FAQ.
- Terms.
- Privacy.
- Copyright and rights information.
- Content and translation policy.
- Author information.
- Support Author.

### Platform Quality

- Security.
- SEO.
- Responsive design.
- Error handling.
- API consistency.
- Performance.
- Test coverage.
- Production build reliability.

---

## 7. Development Environment Precautions

The recorded environment uses:

- Java and Spring Boot.
- Maven.
- Next.js.
- TypeScript / JavaScript.
- Tailwind CSS.
- MySQL.
- Hibernate/JPA.
- Git.

The development MySQL database was previously running and available to the application.

Docker Desktop's daemon was unavailable during an earlier audit.

Verify the actual environment before running commands.

Do not replace the existing development database with a new Docker database.

Do not reset or recreate the database.

---

## 8. Required Working Procedure

Once the next task has been selected:

### Step 1 — Confirm the requirement

Explain what needs to be implemented and why.

### Step 2 — Inspect dependencies

Identify relevant backend modules, frontend components, APIs, database entities and tests.

### Step 3 — Present the implementation plan

List:

- Files likely to change.
- Backend changes.
- Frontend changes.
- Database changes, if necessary.
- Tests required.
- Potential risks.

### Step 4 — Obtain approval when required

Ask before:

- Changing established business rules.
- Introducing new technologies.
- Making architectural changes.
- Applying database migrations.
- Performing destructive operations.
- Expanding the requested scope substantially.

### Step 5 — Implement and test

Make focused changes and verify the actual behavior.

### Step 6 — Report

Provide:

- Changes implemented.
- Files modified.
- Tests executed.
- Test results.
- Remaining issues.
- Any required follow-up work.

---

## 9. Immediate Instruction to the Next AI Assistant

Do not start coding immediately.

First inspect the repository and establish the actual development state.

The Author Portal is the last recorded major implementation focus, but its current state must be verified.

After the audit, recommend the most logical next task based on:

1. The actual repository.
2. The approved feature specifications.
3. The current roadmap phase.
4. Dependencies between modules.
5. The project's lean MVP development philosophy.

Present the findings and recommended next task to the project owner before beginning substantial implementation.

---

## 10. Final Reminder

The objective is to continue Sea of Tales from its actual development state, not from assumptions in historical documentation.

Preserve existing work.

Respect established decisions.

Avoid unnecessary complexity.

Build the essential platform functionality before expanding into launch infrastructure and monetization.

**Inspect first. Plan second. Implement only after the next task is clear.**