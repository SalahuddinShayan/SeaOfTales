# DEVELOPMENT_STATUS.md

**Project:** Sea of Tales  
**Document Type:** Development Status and Handover  
**Status:** Phase 2 — Functionally Complete and Signed Off
**Last Consolidated:** 1 December 2026

---

## 1. Current Project Status

Sea of Tales is being developed as an official web novel translation and publishing platform.

Development follows the four-phase roadmap:

| Phase | Name | Status |
|---|---|---|
| Phase 1 | Translation Foundation | Complete |
| Phase 2 | Platform Development | Functionally Complete and Signed Off |
| Phase 3 | Business and Launch | Not Started |
| Phase 4 | Monetization, Automation and Growth | Not Started |

The current development focus is Phase 3 planning and execution. Phase 2 functionality has been completed and accepted; this does not mean that the platform is production-deployed or commercially ready.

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

**Status: FUNCTIONALLY COMPLETE AND SIGNED OFF (1 DECEMBER 2026)**

Phase 2 focuses on turning the internal translation foundation into a usable web platform.

The intended platform includes:

- Public website and novel catalogue.
- Reader registration and authentication.
- Reader profiles and libraries.
- Chapter reading and access control.
- Comments and reader engagement.
- Author Portal.
- Admin-led editorial operations using the established chapter lifecycle. A dedicated Editor portal/workflow is deferred to Phase 4.
- Administration Portal.
- Role-based permissions.
- Platform currency and early-access functionality.
- Essential SEO, security and performance improvements.
- Sitemap and conservative indexing policy.

Not every planned module needs to be fully developed before the platform can become usable.

The Phase 2 scope is functionally complete. SEO, security, sitemap/indexing, currency presentation, and essential platform functionality are Phase 2 work and are recorded below as complete. The performance review found no measured optimization blocker; two query optimizations remain intentionally deferred. Production setup and deployment verification belong to Phase 3.

---

## 4. Author Portal — Completed Phase 2 Capability

The Author Portal was the primary Phase 2 implementation focus and is now complete and accepted.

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

The final browser acceptance report in this conversation confirms acceptance of the English, Korean, and Japanese Author Portal workflows, with its recorded test-data and coverage limitations. Existing Korean test chapter and historical data were preserved. Do not repeat this acceptance as a Phase 2 task.

### 5.3 Full Maven test suite

The historical full Maven test run produced:

| Result | Count |
|---|---:|
| Passed | 142 |
| Failures | 0 |
| Errors | 8 |
| Skipped | 1 |

All eight errors occurred in `WalletAccountingIntegrationTest` because its
fixtures attempted to credit an administrator's own wallet. The production
service rejects self-credit, and an existing authorization test asserts that
this request is rejected.

The fixtures now use a separate administrator actor and recipient account.
**Verified:** the targeted wallet run passed `WalletAccountingIntegrationTest`
(9 tests) and `AdminWalletCreditAccessTest` (2 tests), with 0 failures, 0 errors,
and 0 skipped. The access test's self-credit rejection assertion passed. Both
test classes use isolated in-memory H2 databases; the development MySQL database
was not used. The full Maven suite was not rerun.

The prior wallet fixture errors are resolved. This targeted result does not
establish that the full Maven suite has no other failures.

### 5.4 Chapter submission defect remediation — 22 November 2026

Backend request validation now requires a chapter number, title and source
content, rejects non-positive/non-integer chapter numbers and enforces the
100,000-character content limit. Validation responses identify the field and
reason. The Author Portal displays localized field-level errors and visible
required markers, with accessible error associations. Translation instructions
remain optional. The existing content-entry guard and localized chapter-number
success confirmation were retained.

**Verified:** targeted backend Author Portal and chapter validation tests passed
13 tests (0 failures, 0 errors, 0 skipped) against the test profile's in-memory
H2 database. Frontend tests passed 48/48; targeted ESLint and `tsc --noEmit`
passed. `npm.cmd run build` passed, including TypeScript validation and static
prerendering. The original implementation-time note that browser acceptance had
not yet occurred is superseded by the final English, Korean, and Japanese
browser acceptance recorded above and in the conversation acceptance report.

### 5.5 Chapter origin tracking — 22 November 2026

Chapter source records now persist `AUTHOR_SUBMISSION`, `ADMIN_CREATED`, or
`LEGACY_UNKNOWN`. Author and Admin creation continue through the shared
`ChapterService` workflow and retain the initial `UPLOADED` state. The Admin
chapter list response and UI show a readable origin label. V6 adds a
non-null `origin` column with a `LEGACY_UNKNOWN` default so existing rows are
not assigned a guessed origin.

**Verified:** targeted backend tests passed 15 tests (0 failures, 0 errors,
0 skipped) using the isolated H2 test profile. Frontend tests passed 49/49;
the existing chapter lifecycle/access integration tests passed 8/8. Targeted
ESLint and `tsc --noEmit` passed; `npm.cmd run build` passed. The migration was
not executed against any database.

### 5.6 Admin People module — 24 November 2026

Added an Admin-only paginated People directory with case-insensitive username
and email search, plus a safe account detail view. Author details show current
novel assignments and paginated chapter contributions filtered to explicit
`AUTHOR_SUBMISSION` origin. The UI explains that attribution is based on the
current novel assignment because chapter sources do not store a submitter ID.
The shared Admin navigation now links to People. No role/status controls,
schema changes, or invitation-history functionality were added.

**Verified:** the focused `AdminPeopleIntegrationTest` passed 4/4 using the
isolated H2 test profile. Frontend tests passed 53/53; ESLint and
`tsc --noEmit` passed; `npm.cmd run build` passed and generated both People
routes. `git diff --check` passed. No development database was accessed and no
migration was run. The full Maven suite was not run.

### 5.7 Admin invitation history — 24 November 2026

Added a paginated Admin invitation history on the existing Invitations page.
The API returns safe invitation fields and derives Used, Expired, or
Available/Pending from persisted use and expiry values. Registration-started
context is shown only for a currently associated unconsumed pending
registration. Pending rows can be reused and overwritten, so historical or
completed registration starts cannot be reconstructed. Existing invite
creation, token display, validation, and resend endpoints remain in place;
history responses contain no tokens, hashes, credentials, or email-delivery
claims. No schema migration was needed.

**Verified:** focused invitation-history and IdentityService tests passed 15/15
using the isolated H2 test profile. Frontend tests passed 56/56; ESLint,
`tsc --noEmit`, and the production build passed. No development database was
used and no migration was run.

### 5.8 Admin editing of existing novels — 24 November 2026

Added Admin-only novel detail, eligible-Author options, and multipart update
operations for the existing title, Author assignment, source language,
description, status, and optional cover replacement. The edit screen is linked
from the Admin novel list and uses the existing language and status options.
Reassignment changes only the current `Novel.authorUsername`; the Author Portal
assignment query updates visibility from that value, while stored chapter
records and origins remain unchanged. Enabled Authors are eligible for new
assignments; an existing disabled Author can remain selected while other
metadata is edited.

**Verified:** `AdminNovelManagementIntegrationTest` passed 4/4 and the existing
`NovelCreationAuthorizationTest` passed 6/6 using the isolated H2 profile.
Frontend tests passed 59/59; ESLint, TypeScript, and the production build
passed, including `/admin/novels/[novelId]/edit`. The selected
`AuthorPortalIntegrationTest` run at that point had one failure in the
required-field assertion (`required` expected, `format` received). This
historical result was superseded by the later Author Portal validation
remediation, whose targeted backend run passed 13 tests. Novel reassignment and
history assertions also passed in the dedicated integration test. No migration
or development database operation was run.

### 5.9 Admin chapter purchase history — 24 November 2026

Added an Admin-only, server-paginated view of completed chapter purchases.
Each safe response identifies the buyer, novel, stored chapter number/title,
amount, currency, status, and timestamp. It resolves the persisted wallet
ledger entry ID and entitlement purchase ID into concise record references;
missing linked rows are reported as unavailable rather than inferred. The
response omits idempotency keys, content hashes, and account credentials. The
page is linked from Admin navigation. Purchase accounting and reader flows
were not changed, and no database migration was required.

**Verified:** `AdminPurchaseHistoryIntegrationTest`,
`ChapterPurchaseIntegrationTest`, `ChapterPurchaseHistoryIntegrationTest`, and
`ChapterPurchaseConcurrencyIntegrationTest` passed (16 tests total). Frontend
tests passed 62/62; ESLint, `tsc --noEmit`, production build, and
`git diff --check` passed. Tests use the isolated H2 test profile; no
development database records were changed.

### 5.10 Admin gift history — 25 November 2026

Added an Admin-only, read-only paginated `/admin/gifts` view and
`GET /api/admin/gifts` endpoint. The safe response includes sender and recipient
IDs/usernames, Pearls, Seashells spent, source type, optional current novel and
chapter context, stored wallet-ledger ID, verified sender debit details when
the linked row matches, and timestamp. It excludes credentials and idempotency
keys. The page labels gifts as reader-to-Author support and explicitly states
that gifts are not Author earnings, wallet credits, or payouts. Gift records,
wallet accounting, and reader behavior were not changed; no migration or
development database write was performed.

**Verified:** `AdminGiftHistoryIntegrationTest`, `PearlGiftIntegrationTest`,
and `PearlGiftRollbackIntegrationTest` passed (13 tests total). Frontend tests
passed 65/65; ESLint, `tsc --noEmit`, production build, and `git diff --check`
passed. The backend test run used isolated H2 databases. The frontend build
generated `/admin/gifts` successfully.

### 5.11 Admin entitlement inspection — 25 November 2026

Added Admin-only, read-only paginated `GET /api/admin/entitlements` and
`/admin/entitlements`. The endpoint exposes safe buyer identity, entitlement
grant and reconciliation fields, purchase status/amount/currency and stored
edition snapshot, plus available novel, chapter, and current edition context.
Missing related rows are represented as unavailable while stored entitlement
and purchase IDs remain visible. Credentials and content hashes are excluded.

The access explanation describes only the recorded relationship between an
entitlement and a completed purchase that matches its buyer and chapter. It is
not a live access decision. The page explains that the existing reader policy
also checks current release/access state, complete edition, and temporary
unavailability; released chapters do not require an entitlement, and
temporary unavailability blocks reading. `ChapterAccessPolicy` and reader
behavior were not changed.

**Verified:** `AdminEntitlementInspectionIntegrationTest`,
`AdminPurchaseHistoryIntegrationTest`, `ChapterPurchaseIntegrationTest`,
`ChapterPurchaseHistoryIntegrationTest`, and
`ChapterPurchaseConcurrencyIntegrationTest` passed (20 tests total) against
isolated H2 test databases. Frontend tests passed 68/68; ESLint,
`tsc --noEmit`, production build, and `git diff --check` passed. The build
generated `/admin/entitlements`. No migration or development database write
was performed.

### 5.12 Admin platform-wide wallet activity — 25 November 2026

Added Admin-only, read-only `GET /api/admin/wallet-activity` and the paginated
`/admin/wallet-activity` page. The endpoint reads the append-only ledger across
wallets, newest first, and returns safe owner/actor identities, signed amount,
currency, balance after, transaction type, timestamp, and persisted credit
reason/note. Purchase and gift IDs are resolved in batches through their
stored wallet-ledger-entry IDs and returned only when owner and transaction
type match. Missing related rows do not remove or fail ledger results.
Idempotency keys and user emails are omitted. The individual-user wallet page,
wallet mutations, and accounting flows were not changed.

**Verified:** `AdminWalletActivityIntegrationTest`,
`WalletAccountingIntegrationTest`, `WalletLedgerRollbackIntegrationTest`,
`ChapterPurchaseIntegrationTest`, `ChapterPurchaseHistoryIntegrationTest`,
`ChapterPurchaseConcurrencyIntegrationTest`, `PearlGiftIntegrationTest`,
`PearlGiftRollbackIntegrationTest`, `AdminPurchaseHistoryIntegrationTest`,
and `AdminGiftHistoryIntegrationTest` passed (42 tests total) against isolated
H2 test databases. Frontend tests passed 71/71; ESLint, `tsc --noEmit`,
production build, and `git diff --check` passed. The build generated
`/admin/wallet-activity`. No migration or development database write was
performed.

### 5.13 Admin Contact Inbox pagination and status filtering — 25 November 2026

The Admin contact-message list now supports an optional server-side status
filter while retaining the existing unfiltered default and newest-first
pagination. `/admin/contact` exposes All, New, In progress, Resolved, and Spam
filters, pagination controls, page totals, and a retry action for list-load
errors. Filter changes reset the page; stale page indexes are clamped when the
result count changes. Existing message detail, sender `mailto:` link, and
status-update operations remain available. No schema or contact-message
workflow changes were made.

**Verified:** `AdminContactMessageIntegrationTest` (3 tests) and
`ContactMessageServiceTest` (4 tests) passed against the test profile's
isolated H2 database. Frontend tests passed 75/75; targeted ESLint,
`tsc --noEmit`, production build, and `git diff --check` passed. No migration or
development database write was performed.

### 5.14 Admin Comment Reports detail information — 26 November 2026

The Comment Reports page now loads the existing report detail endpoint on
demand and displays reporter and comment-author usernames. Handled reports also
show the resolver and resolution timestamp. Missing identities or timestamps
are presented as unavailable; resolution fields remain hidden for pending
reports. Report listing, filters, pagination, and moderation actions retain
their existing behavior. No backend or schema changes were needed.

**Verified:** focused Comment Reports frontend tests passed 5/5; ESLint,
`tsc --noEmit`, production build, and `git diff --check` passed. Backend tests
were not run because the endpoint and DTO were reused without backend changes.

### 5.15 Preserve Comment Reports after comment deletion — 26 November 2026

Comment and reply deletion now removes the comment records and their votes but
retains all associated CommentReport rows. The Admin report detail API returns
the retained report with its stored comment ID, report status, reporter and
resolution information; it marks `commentAvailable` false and leaves comment
content, author, target and parent fields null when the comment is gone. The
Admin detail view explains that the comment text and author are unavailable.
No schema change or development database write was needed.

**Verified:** `CommentApiIntegrationTest` (16 tests) and
`CommentDataLayerIntegrationTest` (5 tests) passed using isolated H2 databases;
focused comment and Comment Reports frontend tests passed 11/11. Affected-file
ESLint, `tsc --noEmit`, production build, and `git diff --check` passed.

### 5.16 Admin Comment Browser — 27 November 2026

Added a read-only, server-paginated `/admin/comments` page and Admin-only
`GET /api/admin/comments`. The endpoint includes comments and replies from all
targets, newest first with ID as a stable tie-breaker. Page-scoped batch lookups
provide safe author names, novel/chapter context, and available parent context.
Missing target or parent records are returned without fabricated context. The
view has loading, empty, error/retry, and pagination states. Search, filtering,
and moderation actions are intentionally out of scope. No schema migration or
development database write was performed.

**Verified:** the three comment backend integration classes passed 21 tests
against isolated H2 databases; focused Admin Comments, reader comment, and
Comment Reports frontend tests passed 14/14. Affected-file ESLint,
`tsc --noEmit`, production build, and `git diff --check` passed.

### 5.17 Reader profile-picture management — 27 November 2026

The authenticated `/account/profile` page now loads the signed-in user's
profile, previews the current picture, and allows Reader accounts to upload a
replacement. `PATCH /api/profiles/me` accepts multipart `profilePicture` data;
the backend validates actual image content using the existing profile-picture
storage policy (JPEG, PNG, or non-animated GIF; 1 MiB and existing dimension
limits). The session username is the only account target. The profile API
continues returning the existing picture URL, and picture responses require
revalidation so a replacement is reflected on public profiles. Failed uploads
or persistence leave the existing picture reference intact; replaced files
are removed only after commit and when no user or unconsumed registration
references them. No schema or migration change was needed.

**Verified:** all 92 frontend tests passed; affected-file ESLint, TypeScript,
production build, and `git diff --check` passed. Backend integration tests were
added but could not be run because Maven and a Maven wrapper are unavailable in
the environment. No development database records were changed.

The follow-up mobile overflow fix applies border-box sizing to the profile
section at mobile widths and constrains the file input and form content to the
card. Desktop styles are unchanged. The focused frontend test asserts these
mobile sizing rules. ESLint, all 92 frontend tests, TypeScript, production
build, and `git diff --check` passed. The exact 390 px document scroll width was
not browser-verified because browser interaction was excluded for this task.

---

## 6. Other Recorded Development Issues

The following issues were identified during earlier development and should be verified against the current repository before being treated as outstanding.

### 6.1 Frontend production build

The `/reset-password` page previously failed production prerendering because
`useSearchParams` was called outside a Suspense boundary. The page now renders
its search-parameter form inside a React Suspense boundary. The reset token,
Spring Boot API request, response message behavior, and Tailwind presentation
are preserved.

**Verified:** `npm.cmd run build` completed successfully after this change.
Next.js reported TypeScript checks complete and generated all 35 static pages,
including `/reset-password`. Other runtime reset-password behavior was not
independently exercised as part of this build check.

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
- Dedicated Editor portal/workflow.
- Genre metadata and catalogue genre filtering.

The initial GPT API integration is placed in Phase 3 by the detailed roadmap and DEC-037. Further translation automation and improvements can continue in Phase 4.

Memberships and advertising should not distract from the essential Phase 2 publishing and reading workflows.

---

## 10. Current Priorities

Phase 2 implementation priorities are complete. Phase 3 planning and execution are next. Before production deployment, carry forward these environment-dependent checks:

1. Explicitly activate Spring's `prod` profile; the repository default remains `dev`.
2. Verify secure cookie attributes and reverse-proxy behavior over the actual HTTPS deployment path.
3. Safely inspect Flyway migration history, especially V5's chapter-number uniqueness constraint, against the populated environment. Do not infer migration state from source files.
4. Obtain a full backend test-suite result after the final changes when practical and before production release; the latest recorded full-suite run predates later focused changes.

These are Phase 3/deployment verification prerequisites, not unfinished Phase 2 application features. Production deployment, CI/CD, backups, business/payment setup, author payouts, business email, licensing outreach, and catalogue acquisition remain Phase 3 work.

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
| Author Portal | Complete and accepted, including English/Korean/Japanese browser acceptance |
| Korean Author Localization | Complete and accepted with recorded test-data limitations |
| Japanese Author Localization | Complete and accepted with recorded test-data limitations |
| Dedicated Editor Portal | Deferred to Phase 4; Admin performs current editorial operations |
| Administration Portal | Complete and accepted for current Phase 2 scope |
| Public Website and Reader Experience | Complete for current Phase 2 scope, with recorded acceptance limitations |
| Comments and Engagement | Complete for current Phase 2 scope |
| Platform Currency and Early Access | Complete for current Phase 2 scope; real-money payment setup is Phase 3 |
| Platform Fundamentals | Complete for Phase 2; deployment verification remains Phase 3 |
| Business Registration | Phase 3 |
| Rights and Licensing | Phase 3 |
| Initial Licensed Catalogue | Phase 3 |
| Production Infrastructure | Phase 3 |
| Advertising | Phase 4 |
| Memberships | Phase 4 |

**Overall status:** Phase 1 is complete. Phase 2 is functionally complete and signed off. Phase 3 is next; production launch readiness is not claimed.

The initial GPT API integration remains a Phase 3 item under DEC-037. Further
translation automation may continue in Phase 4; this distinction is intentional.

### Admin Terminology Management — 26 November 2026

Terminology administration now supports client-side search by source or translated term, scope and enabled-state filters, editing existing entries through a safe update DTO, and enable/disable actions. The update endpoint is restricted to Admin while the existing terminology GET and POST authorization behavior remains unchanged. Creation validation is shared with update validation; duplicate handling remains unchanged and no duplicate policy or schema constraint was added. Disabled entries remain excluded from effective prompt terminology, and enabled novel-specific entries continue to override matching language-wide entries.

**Verified:** focused terminology service, endpoint authorization, and isolated H2 repository tests passed (10 tests); frontend tests passed (81 tests); affected-file ESLint, TypeScript, production build, and `git diff --check` passed. No migration or development-database operation was performed.

### Admin Prompt Instructions Management — 26 November 2026

The existing Prompt Instructions page now supports editing and enable/disable actions. `PUT /api/prompt-instructions/{id}` accepts a dedicated update DTO, reuses creation validation, preserves the stored ID and creation timestamp, and returns 404 for unknown IDs. Only the new PUT endpoint is restricted to Admin. Existing GET and POST authorization behavior was left unchanged; those endpoints remain publicly accessible under the current fallback rule and are recorded for the separate Security / Platform Fundamentals work. Prompt selection, scope applicability, enabled filtering, and priority ordering are unchanged.

**Verified:** focused prompt-instruction service, repository, and endpoint tests passed (10 tests) against isolated H2/mock test contexts. The contemporaneous `AuthorPortalIntegrationTest` run had `missingRequiredFieldsReturnFieldSpecificErrorsWithoutPersisting` fail with `format` instead of `required`; this historical result was superseded by the later Author Portal validation remediation and its passing 13-test targeted backend run. Frontend tests passed (84 tests), affected-file ESLint and TypeScript passed, the production build passed, and `git diff --check` passed. No migration or development-database operation was performed.

**Superseding update (28 November 2026):** the subsequent Platform Fundamentals
Admin API authorization task confirmed and fixed the fallback exposure noted
above. Prompt Instructions and Terminology route families now require Admin
authorization for all methods, including Terminology options. The focused
authorization, service, and repository tests passed (25 total) against the
isolated H2 test database. No migration or development database operation was
performed.

### Platform Fundamentals — Sitemap — implemented 28 November 2026

Added the native Next.js App Router sitemap at `/sitemap.xml`. It includes the documented canonical `https://seaoftales.com` origin (overridable with `SITE_URL`), public static routes, numeric novel detail URLs discovered from the public catalog API, and only chapter URLs whose public novel response marks them `RELEASED`. Purchase-gated and other chapter states are excluded. Unavailable catalog/detail API data degrades safely to static URLs and/or novel-only URLs. The backend API origin is configurable through `BACKEND_API_URL` and defaults to the existing local rewrite target.

No backend, schema, or database changes were made. Verification results are recorded in the task completion report.

### Platform Fundamentals — Public SEO Metadata — implemented 28 November 2026

Added unique titles, descriptions, and canonical URLs for the public Home, Novels, Updates, Authors, About, Contact, FAQ, Terms, Privacy, Copyright, and Content Policy routes. The root title template retains the Sea of Tales identity. Novel detail metadata fetches only the existing public novel response, uses its title and plain-text synopsis, and canonicalizes the existing numeric route. Missing or unavailable API data falls back to a generic novel description without exposing chapter content. The shared canonical URL configuration is now in `frontend/src/lib/site-config.mjs` and is reused by the sitemap and metadata.

**Verified:** focused sitemap and SEO metadata tests passed (7); ESLint for the frontend app and affected helpers passed; `tsc --noEmit` passed after the production build refreshed generated route types; production build passed; `git diff --check` passed (with existing line-ending warnings). No browser verification, backend change, migration, or database operation was performed. Robots/indexing policy and structured data remain out of scope.

### Platform Fundamentals — Indexing Policy — implemented 28 November 2026

Added the native `/robots.txt` route using the shared canonical-site configuration, with crawling allowed for public site pages and novel routes and disallowed for authentication, account, Library, support-gift, Author, Admin, invitation, registration, and user-profile route families. Private page families use shared `noindex, nofollow` metadata. Chapter routes are not globally blocked: their metadata uses the existing anonymous chapter access endpoint, indexes only `READABLE` responses, and applies `noindex` when access is gated, unavailable, invalid, or cannot be verified. The existing sitemap already contains only public static pages, numeric novel URLs, and `RELEASED` chapter URLs, so no sitemap content change was needed.

**Verified:** focused sitemap, metadata, and indexing tests passed (12); affected frontend ESLint, `tsc --noEmit`, production build, and `git diff --check` passed. A local built-app HTTP check returned `/robots.txt` with status 200 and the canonical sitemap URL; login and backend-unavailable chapter pages emitted `noindex`, while About and novel detail pages did not. No browser, backend, database, or migration operation was performed.

### Platform Fundamentals — Robots/noindex policy correction — completed 28 November 2026

Separated crawl prevention from search-result exclusion. Authentication, account, Library, support-author, invitation, and public user-profile routes remain crawlable and emit `noindex, nofollow`, allowing crawlers to observe the directive. Admin, Author Portal, and novel-registration routes are disallowed by robots.txt as crawl-prevention areas and no longer rely on noindex metadata; a disallow request does not guarantee an already-known URL will disappear from search results. Chapter routes remain crawlable for their per-route policy: anonymous `READABLE` responses are indexable, while gated, unavailable, or unverified responses are noindex. Public pages, public novel details, and sitemap behavior remain unchanged.

**Verified:** 13 focused indexing/metadata/sitemap tests passed; affected frontend ESLint, standalone TypeScript, and production build passed; `git diff --check` passed with existing line-ending warnings. Built `/robots.txt` returned HTTP 200 with the expected rules and shared canonical sitemap URL. No authorization or backend behavior changed.

### Platform Fundamentals - CSRF protection - implemented 28 November 2026

Enabled Spring Security 7.1 CSRF protection for unsafe requests using a readable XSRF-TOKEN cookie and the X-XSRF-TOKEN SPA header. The token initializes through same-origin GET /api/auth/csrf behind the existing Next.js /api/* proxy. The session cookie remains HttpOnly. Successful manual login clears the pre-authentication CSRF token; the next token initialization issues a new token, and Spring logout clears the token on logout. No route families or authentication mutations were exempted. A shared frontend fetch wrapper initializes tokens before unsafe same-origin API calls and does not retry mutations.

Verified: backend production compilation passed; focused CSRF integration tests passed 6/6, covering token initialization, unsafe anonymous/authenticated requests, invalid tokens, safe requests, login rotation, logout, and retained Admin authorization. Frontend tests passed 110/110; ESLint, TypeScript, and production build passed. The full backend suite passed 219 tests with 1 skipped and no failures or errors, including the updated existing mutation regressions. No migration or development-database operation was performed. The final authenticated CSRF browser acceptance in this conversation is complete. It does not establish production HTTPS cookie attributes or proxy behavior; verify those during deployment.

### Platform Fundamentals - Password reset session invalidation - implemented 28 November 2026

Successful password resets now mark every registered session for that account expired after the reset transaction commits. Login registers the manually created Spring Security session, and ConcurrentSessionFilter invalidates expired sessions on their next request. Failed reset attempts do not schedule session invalidation. Focused reset integration tests passed 2/2; IdentityServiceTest and SecurityCsrfIntegrationTest also passed (18 tests). No migration or development-database operation was performed.
### Admin currency presentation - completed 28 November 2026

Admin chapter purchase, entitlement price, platform wallet activity, and individual wallet ledger amounts now use the shared SeashellAmount component. Signed ledger amounts preserve credit/debit direction, and transaction-type labels remain unchanged. Focused frontend coverage and the complete frontend test suite passed (113 tests); affected-file ESLint, TypeScript, production build, and git diff checks passed. No backend, ledger, database, or Reader-facing currency behavior changed.

### Platform Fundamentals - Production SQL logging - completed 29 November 2026

Verbose SQL output, SQL formatting, and Hibernate bind-parameter TRACE logging are now configured in the development profile only. The production profile explicitly disables spring.jpa.show-sql, Hibernate SQL DEBUG output, SQL formatting, and Hibernate bind logging. No repository deployment configuration establishes prod profile activation; production launch must activate that profile externally. Effective property-file settings were inspected, but production runtime behavior was not tested.

## Phase 2 Sign-Off — 1 December 2026

Phase 2 is functionally complete and signed off. The public website and Reader
workflows are implemented with their recorded acceptance limitations. Reader
profile-picture backend integration tests were added but were not run at the
original implementation checkpoint because Maven was unavailable; exact
post-fix mobile measurements were also not recorded in that checkpoint. The
focused mobile and malformed-image fixes followed their acceptance findings,
but this closeout does not claim a broad route-by-route browser sweep. The
Author Portal is complete and accepted in English, Korean, and Japanese; keep
its existing Korean test chapter and historical test data. Admin operations
and Platform Fundamentals are complete for the accepted Phase 2 scope. Final
CSRF browser verification is complete according to the acceptance report in
this conversation. The older pending-acceptance notes and the earlier
AuthorPortalIntegrationTest required/format failure are superseded by the
later acceptance report and passing targeted validation tests.

The full backend suite was last recorded as 219 passed, 1 skipped, with no
failures or errors before later focused changes. Focused regression results are
recorded alongside the relevant work. Obtain a post-final-change full-suite
result before production release when practical.

The performance assessment intentionally deferred removing chapter content
from novel-detail retrieval because the current flow uses it for validation
and pricing. Home/Updates chapter-query fan-out is present, but no measured
catalogue-scale impact establishes it as a blocker. Do not add caching or
optimize either path without new evidence.

Phase 2 sign-off is not production launch readiness. Before deployment,
explicitly activate the `prod` Spring profile (the repository defaults to
`dev`), verify secure cookie attributes and forwarded-proxy behavior over the
actual HTTPS path, and safely verify Flyway history in the populated
environment, especially V5's chapter-number uniqueness constraint. Do not
infer applied migration state from these source-only records. Production
deployment, CI/CD, backups, business/payment setup, licensing and catalogue
acquisition remain Phase 3 work.
