# NEXT_TASK.md

**Project:** Sea of Tales  
**Document Type:** Development Checkpoint  
**Status:** Phase 2 Signed Off; Phase 3 Next
**Last Consolidated:** 1 December 2026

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

**Phase 3 — Business, Infrastructure and Launch**

Recorded roadmap status:

| Phase | Status |
|---|---|
| Phase 1 — Translation Foundation | Complete |
| Phase 2 — Platform Development | Functionally Complete and Signed Off |
| Phase 3 — Business and Launch | Next; implementation not yet started |
| Phase 4 — Monetization, Automation and Growth | Not Started |

Phase 2 is functionally complete and signed off. The next project focus is Phase 3 planning and execution; production launch readiness is not implied.

---

## 3. Phase 2 Sign-Off and Phase 3 Next Steps

The Author Portal, accepted Admin scope, public website and Reader functionality, and Phase 2 Platform Fundamentals are complete. Final Author Portal browser acceptance in English, Korean, and Japanese and final authenticated CSRF browser verification are recorded in this conversation. Preserve the existing Korean test chapter and historical test data. Do not repeat these acceptance tasks.

The historical Author Portal and wallet test results below are checkpoints from earlier implementation; later remediation and acceptance records supersede the stale pending/failure language. See `DEVELOPMENT_STATUS.md` for the consolidated Phase 2 record.

### Phase 3 prerequisites before production deployment

- Explicitly activate Spring's `prod` profile; the repository default remains `dev`.
- Verify secure cookie attributes and forwarded-proxy behavior over the actual HTTPS deployment path.
- Safely verify Flyway migration history in the populated environment, especially V5's chapter-number uniqueness constraint. Do not apply, repair, roll back, or otherwise alter migrations or data as part of this checkpoint.
- Obtain a full backend suite result after final changes when practical and before production release; the latest recorded full suite predates later focused changes.
- Continue Phase 3 production deployment, CI/CD, backups, business/payment setup, author payouts, business email, licensing outreach, and initial catalogue work according to approved scope.

These are Phase 3 or deployment prerequisites, not unfinished Phase 2 application functionality.

### Historical Author Portal implementation checkpoints

The latest documented implementation focus had been the Author Portal MVP.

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

### Current verification update

**Reader profile-picture management completed (27 November 2026):** the
authenticated profile page now supports updating the signed-in Reader's
profile picture through the existing image storage policy and `/api/profiles/me`
multipart endpoint. Backend validation checks image content, format, size, and
dimensions; the existing profile URL serves the replacement after revalidation.
No migration or development database write was performed. All 92 frontend
tests, affected-file lint, TypeScript, and production build passed. Backend
integration tests were added but were not run at that checkpoint because Maven
was unavailable. The later final Author Portal browser acceptance is complete.

The `/reset-password` production build failure was fixed by placing the
`useSearchParams()` form inside a React Suspense boundary. `npm.cmd run build`
now passes, including TypeScript validation and prerendering of `/reset-password`.

**Wallet fixture correction completed:** `WalletAccountingIntegrationTest` now
uses a separate administrator actor and recipient for administrative credits.
The targeted run passed all 9 accounting tests and both tests in
`AdminWalletCreditAccessTest` (11 total, 0 failures, 0 errors, 0 skipped).
The existing no-self-credit rejection check passed. Both classes use isolated
in-memory H2 databases; the development MySQL database was not used. The full
Maven suite was not rerun.

**Author Portal submission remediation completed:** frontend and backend
validation now cover required fields, positive integer chapter numbers and the
100,000-character source-content boundary. Targeted backend, frontend, lint,
TypeScript and production-build checks passed. The later final browser
acceptance is complete.

**Admin People module completed (24 November 2026):** the read-only paginated
user directory, account detail, and current-assignment Author submission view
are implemented and verified. Author submission attribution is limited to
novels currently assigned to the username. Invitation history remains a
separate task; invitation behavior and APIs were not changed as part of People.

**Admin invitation history completed (24 November 2026):** paginated safe
history is integrated into the existing Invitations page. Status is derived
from used and expiry fields, and registration context reflects only an
unconsumed pending row currently linked to that invitation. Existing creation
and resend workflows remain available. No migration or development database
write was performed.

**Admin novel editing completed (24 November 2026):** existing novel metadata,
status, and Author assignment can be updated through Admin-only endpoints and
an edit route linked from the novel list. Reassignment uses the existing
current-assignment Author Portal lookup and does not rewrite chapter history.
The dedicated novel and creation authorization tests passed. The then-recorded
Author Portal required-field assertion failure was superseded by the later
validation remediation and its passing targeted tests.

**Admin chapter purchase history completed (24 November 2026):** an Admin-only
paginated `/admin/purchases` page and `GET /api/admin/purchases` endpoint expose
completed chapter purchase records and their existing wallet-ledger and
entitlement references. No purchase, wallet, or reader behavior was changed;
no schema change or development database operation was needed.

**Admin Gift History completed (25 November 2026):** a read-only paginated
`/admin/gifts` page and `GET /api/admin/gifts` endpoint expose persisted gift
records, sender/recipient, current source context where available, gift amounts,
and a validated wallet debit reference. Gifts are labeled as reader-to-Author
support, not earnings or payout. Focused backend and frontend tests passed; the
production build, lint, TypeScript check, and final diff check passed. No
migration or development database write was performed.

**Admin Entitlement Inspection completed (25 November 2026):** a read-only,
paginated `/admin/entitlements` view and `GET /api/admin/entitlements` endpoint
show persisted entitlement-to-purchase relationships, safe user identity,
chapter/novel context, and edition/version records. Its explanation describes
the stored matching completed-purchase basis without claiming live access;
current reader policy behavior remains unchanged. Focused backend regressions,
frontend tests, lint, TypeScript, production build, and diff check passed. No
migration or development database write was performed.

**Admin platform-wide Wallet Activity completed (25 November 2026):** a
read-only paginated `/admin/wallet-activity` page and
`GET /api/admin/wallet-activity` endpoint expose safe ledger records across
users with transaction details and matching purchase/gift references. The
individual-user wallet workflow and accounting behavior remain unchanged.
Focused wallet, purchase, gift, frontend, lint, TypeScript, build, and diff
checks passed; no migration or development database write was performed.

**Admin Contact Inbox pagination and filtering completed (25 November 2026):**
the existing Admin list endpoint now optionally filters by message status, and
`/admin/contact` exposes all four filters, server-side pagination, and a retry
action. Existing message details and status updates remain available. Focused
backend tests passed 7/7 against isolated H2; frontend tests passed 75/75, and
lint, TypeScript, production build, and diff checks passed. No migration or
development database write was performed.

**Admin Comment Reports detail information completed (26 November 2026):**
the report page now fetches the existing detail endpoint on demand and shows
reporter/comment-author identities plus resolver and resolution time for
handled reports. Missing values have safe fallbacks. Focused frontend tests
passed 5/5, and lint, TypeScript, production build, and diff checks passed. No
backend changes or database operations were needed.

**Admin Comment Browser completed (27 November 2026):** the read-only
`/admin/comments` page and Admin-only paginated API browse comments and replies
across targets. It shows safe author, target, timestamp, and available parent
context. Search, filtering, and moderation actions were excluded; missing
target or parent records remain unavailable rather than being inferred.

**Admin status:** the accepted Phase 2 Admin workstream is complete. The read-only
Comment Browser and existing Comment Reports workflow are the recorded scope;
do not reopen Admin work as the next task.

**Acceptance status:** Author Portal browser acceptance in English, Korean,
and Japanese, and final authenticated CSRF browser verification, are complete
per this conversation's reports. Do not modify the existing Korean test chapter
or historical test data. The V5 migration's applied state remains unverified;
verify it safely against the populated environment before production deployment.

---

> **Historical handover note:** Sections 4 through 10 below are retained from
> the 20 November checkpoint. Their repository-audit and next-task-selection
> instructions are superseded by the Phase 2 sign-off and Phase 3 priorities
> above. Do not treat those sections as the current task.

## 4. Historical: First Task Repository Audit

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

## Current Phase 2 Sign-Off

Phase 2 is functionally complete and signed off. The Author Portal, Admin workstream, public website and Reader functionality, and Platform Fundamentals are complete for the accepted scope. Final English/Korean/Japanese Author Portal browser acceptance and final authenticated CSRF browser verification are complete per this conversation. Preserve the existing Korean test chapter and historical test data.

The Phase 2 performance review intentionally deferred novel-detail chapter-content retrieval changes because the content remains relevant to validation and pricing. Home/Updates query fan-out has not demonstrated measured impact. Neither is a launch blocker on current evidence.

Next project focus: Phase 3 planning and execution. Before production deployment, explicitly activate the `prod` Spring profile (the repository defaults to `dev`), verify secure cookie attributes and forwarded-proxy behavior over the actual HTTPS deployment, safely verify Flyway history in the populated environment (especially V5), and obtain a post-final-change full backend test result when practical. Do not apply or alter migrations or data as part of this documentation checkpoint.

Production deployment, CI/CD, backups, business/payment setup, author payouts, business email, licensing outreach, and initial catalogue acquisition remain Phase 3 work. Dedicated Editor portal/workflow, genre metadata and catalogue filtering, advertising, memberships/subscriptions, and growth features remain deferred to Phase 4. Initial GPT API integration remains Phase 3 under DEC-037; further automation may continue in Phase 4.
