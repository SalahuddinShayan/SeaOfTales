# Sea of Tales — Feature Specifications

**Document purpose:** Define the business modules, their responsibilities, expected functionality, workflows, and boundaries.

**Project:** Sea of Tales
**Current development phase:** Phase 3 — Business, Infrastructure and Launch
**Current implementation focus:** Phase 2 is functionally complete and signed off; see `DEVELOPMENT_STATUS.md` for Phase 3 prerequisites and current status.

---

# 1. Purpose and Scope

This document describes the functional design of Sea of Tales.

It distinguishes between:

- The long-term platform vision.
- Features included in the four-phase roadmap.
- Current implementation.
- Features that remain planned or undecided.

A feature described here is not necessarily implemented.

Actual implementation status must be verified against the repository and maintained in `DEVELOPMENT_STATUS.md`.

The platform is intended to support four primary user groups:

1. Readers.
2. Authors.
3. Translators and editors.
4. Administrators.

The platform must also support the business relationships with original authors, publishers, and rights holders.

# 2. Business Module Overview

The intended business modules are:

1. User
2. Novel
3. Chapter
4. Translation Pipeline
5. Knowledge
6. Workflow
7. Comment
8. Library
9. Notification
10. Search
11. Customer Payment
12. Royalty and Revenue
13. Rights and Licensing
14. Administration
15. Analytics

These are business-domain responsibilities. They do not necessarily correspond one-to-one with the current source-code package structure.

Each module must have a clearly defined owner and responsibility.

---

# 3. User Module

## 3.1 Responsibility

The User Module manages platform identities and user-related information.

It is responsible for:

- User registration.
- User authentication integration.
- User profiles.
- Account information.
- User preferences.
- User status.
- Role assignments.
- Account-related operations.

Authentication and authorization may use shared security infrastructure, but user-related business data belongs to the User Module.

## 3.2 User Categories

The platform is expected to support:

- Reader.
- Author.
- Translator.
- Editor / Proofreader.
- Administrator.

A person may potentially hold more than one role, depending on the permission model.

Administrators may require access to functions across multiple roles.

## 3.3 Reader Features

Readers should eventually be able to:

- Register and sign in.
- Manage their profiles.
- Set reading preferences.
- Maintain their library.
- View reading activity where supported.
- Access purchased or otherwise unlocked chapters.
- Manage account settings.

## 3.4 Author Features

Authors are contributors associated with novels registered by platform administrators.

They should eventually be able to:

- Sign in.
- View assigned novels.
- View submitted chapters.
- Submit original source chapters.
- Track submission progress.
- View relevant editorial feedback or instructions.
- Access earnings information when the payment system is implemented.

Authors do not automatically have the right to register novels or control publication.

## 3.5 Editor Features

Editors should eventually be able to:

- Sign in.
- View assigned editorial work.
- Access relevant source material and translations.
- Review translations.
- Edit translations.
- Record editorial decisions.
- Track assigned work.

## 3.6 Administrator Features

Administrators should be able to:

- Manage users.
- Manage roles and permissions.
- Manage author and editor assignments.
- Manage account status.
- Access administrative functions.

## 3.7 Language Preferences

The Author Portal currently supports English, Japanese, and Korean language preferences.

The preference is configured during author onboarding.

A general platform-wide internationalization strategy remains a broader requirement to evaluate as the public platform develops.

---

# 4. Novel Module

## 4.1 Responsibility

The Novel Module manages novel metadata and the platform's novel catalogue.

It is responsible for:

- Novel registration.
- Novel metadata.
- Novel descriptions.
- Novel titles.
- Original language information.
- Translation language information.
- Genre and categorization.
- Novel status.
- Cover information.
- Author associations.
- Public novel information.

## 4.2 Novel Registration

Novel registration is an administrative responsibility.

A novel must not be registered for publication merely because an author submits it.

The intended process is:

1. Sea of Tales establishes the necessary agreement or permission with the original publisher or rights holder.
2. An administrator registers the novel.
3. The administrator records the relevant novel information.
4. The administrator assigns the appropriate author or contributors.
5. The novel becomes available to the relevant internal workflows.

Authors are not original publishers by default and do not independently create platform novels.

## 4.3 Novel Information

The novel system should eventually support:

- Original title.
- Translated title.
- Slug.
- Description.
- Cover image.
- Original language.
- Target language.
- Genre.
- Tags, if required.
- Novel status.
- Publication information.
- Associated authors.
- Associated translators and editors where appropriate.

The exact metadata schema should be determined by actual product requirements.

## 4.4 Public Novel Pages

A public novel page should provide:

- Novel title.
- Cover.
- Description.
- Author information.
- Genre and language information.
- Publication status.
- Chapter list.
- Reading access information.
- Relevant reader interactions.

Planned route:

`/novels/{slug}`

## 4.5 Novel Administration

Administrators should be able to:

- Register novels.
- Update metadata.
- Manage assignments.
- Manage publication information.
- Control availability.
- Manage novel status.

The exact administrative workflow remains subject to implementation planning.

---

# 5. Chapter Module

## 5.1 Responsibility

The Chapter Module manages source chapters and published chapter records.

It is responsible for:

- Chapter identification.
- Chapter numbering.
- Chapter titles.
- Source content.
- Chapter metadata.
- Chapter status.
- Novel association.
- Source material integrity.
- Chapter access information.
- Publication-related chapter data.

## 5.2 Source Material

Original source material must be preserved.

The platform should maintain a clear distinction between:

- Original source content.
- Translation content.
- Edited translation content.
- Published chapter editions.

Source material must not be silently overwritten by translation or editorial operations.

## 5.3 Chapter Submission

Authors submit already-published original source chapters for novels assigned to them.

The Author Portal submission form currently contains five fields:

1. Novel.
2. Chapter number.
3. Original chapter title.
4. Original chapter content.
5. Optional translation instructions.

The novel selection must be restricted to novels assigned to the authenticated author.

Chapter numbers must be positive integers.

Duplicate chapter numbers within the same novel must be prevented.

The current source-content limit is 100,000 characters.

The current translation-instructions limit is 4,000 characters.

These constraints must be enforced by the backend, with corresponding frontend validation for usability.

## 5.4 Chapter Progress

Authorized users should be able to view chapter progress according to their roles.

The information available to each role must be limited to what is necessary for that role.

For example:

- Authors can see their submission and progress information.
- Editors can see work assigned to them.
- Administrators can access broader operational information.
- Readers can see published chapter information.

Internal source content and translation instructions must not be exposed through APIs intended only for progress information.

## 5.5 Chapter Reading

Readers should eventually be able to:

- Open a published chapter.
- Read its content.
- Navigate between chapters.
- View relevant chapter information.
- Access the chapter according to its access rules.

Planned route:

`/novels/{novelSlug}/chapters/{chapterSlug}`

## 5.6 Publication Control

Publication is controlled by platform management.

Authors and editors do not have independent release authority.

Administrators or authorized management personnel determine:

- Whether a chapter can be published.
- Publication timing.
- Release policies.
- Early Access settings.
- Public availability.

The platform should not assume that submitting or approving a chapter automatically makes it public.

---

# 6. Translation Pipeline Module

## 6.1 Responsibility

The Translation Pipeline manages the process of converting original source chapters into finalized translated editions.

It coordinates:

- Source material.
- Knowledge retrieval.
- Prompt construction.
- Translation input.
- Response parsing.
- Post-processing.
- Formatting.
- Validation.
- Editorial review.
- Final edition creation.

## 6.2 Intended Pipeline

The intended workflow is:

    Source Chapter
          |
          v
    Knowledge Retrieval
          |
          v
    Prompt Builder
          |
          v
    Translation
          |
          v
    Post Processing
          |
          v
    Formatting
          |
          v
    Validation
          |
          v
    Editor Review
          |
          v
    Final Chapter Edition
          |
          v
    Knowledge Update

## 6.3 Manual Translation in Initial Implementation

Phase 1 established the translation workflow without direct AI API integration.

The translator or operator can use an external AI service manually.

The platform prepares the necessary information and accepts the resulting translation.

The objective is to make the translation process structured and repeatable before automating communication with an AI provider.

## 6.4 Prompt Builder

The Prompt Builder should combine:

- Original chapter content.
- Novel-specific translation instructions.
- Relevant glossary entries.
- Character and terminology information.
- Style rules.
- Relevant translation context.

The resulting prompt should provide sufficient context for consistent translation.

## 6.5 Response Parsing

The platform should accept an external AI response and process it into the expected internal representation.

Parsing must be deterministic where possible.

Unexpected or malformed responses should be reported rather than silently accepted.

## 6.6 Post Processing and Formatting

Formatting is a deterministic system responsibility.

AI-generated content may be probabilistic, but formatting rules should be predictable.

The platform should handle supported formatting requirements consistently.

Editors should focus on translation quality rather than repeatedly fixing formatting.

## 6.7 Validation

The system should validate translation output before it proceeds to editorial review.

Validation may include:

- Structural checks.
- Formatting rules.
- Required content checks.
- Response integrity.
- Supported HTML or content restrictions.
- Other translation-specific rules.

Validation must not be confused with editorial approval.

## 6.8 Editorial Review

Editors review translation quality.

Their responsibilities include:

- Correcting meaning.
- Improving readability.
- Checking consistency.
- Reviewing terminology.
- Correcting linguistic problems.
- Approving the editorial result.

AI output must never be treated as automatically publishable merely because it passes technical validation.

## 6.9 Final Chapter Edition

The system should produce a finalized translated chapter edition after the required workflow and editorial checks.

The published edition should be distinguishable from the original source material and intermediate translation work.

## 6.10 Future AI Integration

Direct AI API integration is planned for Phase 3.

The integration should reuse the existing translation pipeline.

The AI provider must remain replaceable without requiring the pipeline to be redesigned.

---

# 7. Knowledge Module

## 7.1 Responsibility

The Knowledge Module manages accumulated translation knowledge.

Its purpose is to improve consistency and reduce repeated terminology work.

## 7.2 Knowledge Categories

Knowledge may include:

- Characters.
- Skills.
- Locations.
- Organizations.
- Titles.
- Glossary entries.
- Translation memory.
- Style rules.
- World information.

## 7.3 Novel-Specific Knowledge

Each novel should maintain its own relevant knowledge base.

Knowledge associated with one novel should not automatically be applied to unrelated novels.

Shared knowledge may be considered later where there is a genuine need.

## 7.4 Glossary

The glossary should support:

- Source terms.
- Approved translations.
- Context or descriptions.
- Relevant categories.
- Novel association.
- Approval status.
- Historical changes where necessary.

The system should help identify terminology relevant to a chapter.

## 7.5 Knowledge Updates

New terminology identified during translation or editorial review should be reviewed before becoming part of the approved knowledge base.

The system should avoid automatically treating every AI-generated term as authoritative.

Approved knowledge should be reusable in future translation work.

---

# 8. Workflow Module

## 8.1 Responsibility

The Workflow Module coordinates the operational states and transitions of platform work.

It should provide a consistent way to understand what stage a chapter or task has reached.

## 8.2 Translation Workflow

The translation workflow may include states corresponding to:

- Source uploaded.
- Translation preparation.
- Translation received.
- Validation.
- Editorial review.
- Revision.
- Approval.
- Final edition.
- Publication.

The exact state names and transitions must be defined by the implemented workflow.

## 8.3 Role-Based Workflow Access

Different users have different workflow responsibilities.

Authors submit source material and track progress.

Translators perform translation work.

Editors review and improve translations.

Administrators manage operational decisions and publication.

No role should receive authority merely because it can view a workflow record.

## 8.4 Publication Workflow

Publication decisions remain under authorized management control.

The workflow must not allow authors or editors to independently release chapters.

## 8.5 Chapter Instructions

The platform should support chapter-level instructions for communication related to a specific chapter.

For the Author Portal MVP, authors can provide optional translation instructions during submission.

Direct author-editor communication currently relies on email where necessary.

An internal private messaging system is not planned for the MVP.

---

# 9. Comment Module

## 9.1 Responsibility

The Comment Module manages reader discussions and interactions associated with platform content.

The intended experience is similar in general concept to a Disqus-style commenting system.

## 9.2 Expected Features

The system may support:

- Chapter comments.
- Replies.
- Comment moderation.
- Reporting.
- User attribution.
- Comment visibility rules.
- Administrative removal or moderation.

## 9.3 Boundaries

Comments are distinct from private communication between authors, translators, editors, and administrators.

The Comment Module should not become a general-purpose internal messaging system.

The exact comment features and moderation rules remain to be finalized.

---

# 10. Library Module

## 10.1 Responsibility

The Library Module manages a reader's saved novels and reading-related organization.

## 10.2 Expected Features

Readers should eventually be able to:

- Add novels to their library.
- Remove novels from their library.
- Bookmark content.
- Maintain reading progress where supported.
- Return to previously read novels.

The exact distinction between library entries, bookmarks, and reading history should be established during implementation.

---

# 11. Notification Module

## 11.1 Responsibility

The Notification Module manages platform-generated notifications.

## 11.2 Expected Notification Events

Potential notification events include:

- New chapter releases.
- Updates to followed novels.
- Author submission status changes.
- Editorial feedback.
- Important account events.
- Payment-related events.

## 11.3 Delivery Channels

Email is an expected notification channel.

In-platform notifications may also be required.

Email and in-platform notifications should be treated as separate delivery channels.

A dedicated real-time notification system is not currently required.

## 11.4 Notification Preferences

Users may eventually need control over which notifications they receive and through which channels.

The exact preference system remains to be defined.

---

# 12. Search Module

## 12.1 Responsibility

The Search Module helps users discover novels and relevant platform content.

## 12.2 Expected Novel Discovery Features

The public novel discovery experience should support:

- Search by novel title.
- Search by author where appropriate.
- Genre filtering (deferred; not part of Phase 2).
- Language filtering.
- Status filtering.
- Sorting.
- Other useful filters when justified.

## 12.3 Search Implementation

A custom search implementation using MySQL is the initial direction.

A dedicated search engine is not currently selected.

The decision should be revisited only when catalogue size, search complexity, or performance requirements justify it.

---

# 13. Customer Payment Module

## 13.1 Responsibility

The Customer Payment Module manages reader-facing financial transactions.

It is responsible for the platform's customer payment operations.

## 13.2 Expected Features

The broader platform plan includes:

- Platform currency.
- Currency purchases.
- Chapter purchases.
- Chapter access and locking.
- Early Access purchases.
- Transaction history.
- Payment status.
- Payment-provider integration.

## 13.3 Payment Gateway

Razorpay is the preferred payment gateway direction.

Actual business onboarding and payment-provider setup belong to Phase 3.

## 13.4 Financial Integrity

Financial operations must be traceable.

The system should maintain appropriate transaction records.

Financial records must not be silently overwritten.

The exact wallet, currency, purchase, refund, and reconciliation rules must be defined in dedicated specifications before implementing or changing financial behavior.

---

# 14. Royalty and Revenue Module

## 14.1 Responsibility

The Royalty and Revenue Module manages the platform's financial obligations and revenue distribution.

It is separate from reader-facing payment processing.

## 14.2 Expected Responsibilities

It may manage:

- Author revenue shares.
- Publisher revenue shares.
- Royalty calculations.
- Revenue records.
- Author earnings.
- Payment eligibility.
- Payout history.
- Financial reconciliation.

## 14.3 Financial Principles

- Financial records must be traceable.
- Financial history must be preserved.
- Calculations should be reproducible.
- Historical financial records must not be silently overwritten.
- Revenue and royalty rules must be explicit.
- Payment operations must be auditable.

The actual revenue-sharing percentages and contractual rules must be established through business agreements.

Previously discussed percentages are proposals unless explicitly approved as final policy.

---

# 15. Rights and Licensing Module

## 15.1 Responsibility

The Rights and Licensing Module manages the legal and operational relationships that allow Sea of Tales to publish translated works.

This is a core business domain, not an optional administrative feature.

## 15.2 Expected Responsibilities

The system may eventually manage:

- Original publishers.
- Rights holders.
- Authors and licensors.
- Licensing agreements.
- Publication permissions.
- Language rights.
- Territory rights.
- Contract periods.
- Exclusivity.
- Revenue-sharing terms.
- Renewal and expiration information.

## 15.3 Novel Registration Dependency

A novel should be registered for official publication only after the required rights or permissions have been established.

The administrator records the relevant novel and assigns contributors.

Authors do not independently establish publication rights by submitting a chapter.

## 15.4 Implementation Timing

Rights and licensing operations are essential to the business.

Formal business outreach and acquisition of the initial licensed catalogue belong to Phase 3.

The precise software implementation scope should be determined separately from the business acquisition process.

---

# 16. Administration Module

## 16.1 Responsibility

The Administration Module provides authorized platform operators with the tools needed to manage Sea of Tales.

## 16.2 Expected Features

Administrators should eventually be able to manage:

- Users.
- Roles and permissions.
- Novels.
- Chapters.
- Author assignments.
- Editor assignments.
- Translation workflows.
- Publication decisions.
- Chapter releases.
- Platform settings.
- Moderation.
- Financial operations where authorized.
- Rights and licensing information.

## 16.3 Publication Authority

Publication and release control belong to authorized administration or management personnel.

Authors and editors do not receive release authority by default.

## 16.4 Administrative Access

Administrative access must be enforced by the backend.

The frontend must not be treated as the security boundary.

Administrative actions affecting important business data should be traceable.

---

# 17. Analytics Module

## 17.1 Responsibility

The Analytics Module provides information that helps platform operators understand platform usage and performance.

## 17.2 Expected Areas

Potential analytics include:

- Reader activity.
- Novel readership.
- Chapter readership.
- Reader engagement.
- Popular novels.
- Author performance.
- Platform growth.
- Revenue information.
- Conversion and retention metrics.

## 17.3 External Analytics

Google Analytics is already familiar and has been used for Eastern Wordsmith.

It may be used for public website analytics.

Internal business analytics and operational reporting remain separate concerns.

---

# 18. Public Website

The public website is a major part of Phase 2.

Its purpose is to allow readers to discover and read novels without requiring access to internal administrative tools.

## 18.1 Core Discovery Pages

| Page | Route |
|---|---|
| Home | `/` |
| Novels | `/novels` |
| Novel Page | `/novels/{novelId}` (numeric ID) |
| Chapter Reader | `/novels/{novelId}/chapters/{chapterId}` (numeric IDs) |

The Novels page may include an Updates view or filter instead of requiring a separate Updates page.

## 18.2 Information Pages

| Page | Route |
|---|---|
| About | `/about` |
| Contact | `/contact` |
| FAQ / Help | `/faq` |
| Terms of Service | `/terms` |
| Privacy Policy | `/privacy` |
| Copyright / Rights | `/copyright` |
| Content / Translation Policy | `/content-policy` |

These are independent public information pages.

## 18.3 Author Discovery

| Page | Route |
|---|---|
| Authors | `/authors` |
| Author Page | `/authors/{slug}` |

A public Series page is intentionally excluded for now.

Series grouping may be introduced later if actual product or data-model requirements justify it.

## 18.4 Reader / Platform Pages

| Page | Route |
|---|---|
| Support Author | `/support-author` |
| Membership | Phase 4 planned feature; no current route is implied |

The Support Author page may initially be informational.

The Membership page belongs to the broader monetization plan and does not imply that memberships are part of the current MVP.

---

# 19. Reader Experience

The reader-facing platform should eventually support:

- Browsing novels.
- Searching and filtering.
- Viewing novel information.
- Reading published chapters.
- Navigating between chapters.
- Maintaining a personal library.
- Bookmarking.
- Comments and discussions.
- Reactions.
- Chapter access restrictions.
- Early Access.
- Platform currency.
- Chapter purchases.
- Supporting authors.

The reading experience is a central product feature.

The chapter reader should prioritize readability, navigation, and consistent presentation.

---

# 20. Author Portal — MVP Specification

## 20.1 Purpose

The Author Portal provides a controlled interface for contracted content contributors to submit source chapters and monitor their progress.

It is not a self-service publishing system.

## 20.2 Author Onboarding

An administrator registers the author and assigns the relevant novels.

The author's preferred portal language is configured during onboarding.

Supported languages currently include:

- English.
- Japanese.
- Korean.

## 20.3 Dashboard

Authors should be able to:

- View assigned novels.
- See chapter counts.
- View recent activity.
- View chapter progress.
- Navigate to chapter submission.

## 20.4 Chapter Submission

The submission form contains exactly five fields:

1. Novel — assigned novels only.
2. Chapter number — positive integer.
3. Original chapter title.
4. Original chapter content.
5. Translation instructions — optional.

Validation requirements:

- Chapter number must be an integer greater than or equal to 1.
- Duplicate chapter numbers within the same novel must be rejected.
- Original content must not exceed 100,000 characters.
- Translation instructions must not exceed 4,000 characters.
- Required fields must be validated on the backend.
- Frontend validation should provide immediate feedback.
- The authenticated author must be authorized to submit to the selected novel.

## 20.5 Submission Status

A successful source chapter submission enters the `UPLOADED` state.

Authors can view submission progress and relevant status information.

## 20.6 Author Restrictions

Authors cannot:

- Register novels.
- Assign novels to themselves.
- Submit chapters for unassigned novels.
- Edit submitted source chapters.
- Edit translations.
- Publish chapters.
- Schedule releases.
- Change workflow statuses.
- Manage pricing.
- Manage Early Access settings.
- Manage other authors.

These restrictions are intentional.

## 20.7 Communication

Chapter-level translation instructions are supported.

Direct communication may take place through email.

An internal private messaging system is not planned for the MVP.

## 20.8 Data Exposure

Progress endpoints must not expose unnecessary source content, translation instructions, or translated chapter content.

API responses must be limited to information required by the Author Portal.

---

# 21. Dedicated Editor Portal — Deferred to Phase 4

The platform currently performs editorial operations through the Admin interface and the established chapter creation-to-edition workflow. A separate Editor portal, Editor role workflow, and editor assignment UI are deferred to Phase 4. The following describes possible future scope, not a Phase 2 completion requirement.

Expected capabilities include:

- Viewing assigned work.
- Accessing source chapters.
- Accessing relevant translation knowledge.
- Using prepared translation prompts.
- Submitting translation responses.
- Reviewing validation results.
- Editing translations.
- Reviewing terminology.
- Recording editorial decisions.
- Creating final chapter editions.

The exact interface, workflow states, and permission boundaries require detailed implementation planning.

The Editorial Portal must not grant publication authority by default.

---

# 22. Administration Portal — Phase 2 Complete and Accepted

The Phase 2 Admin operational interface is implemented and accepted. It provides the current operational capabilities recorded in `DEVELOPMENT_STATUS.md`, including People and invitation visibility, novel and chapter management, terminology and prompt-instruction management, financial record inspection, contact handling, comment reports, and the read-only platform-wide comment browser.

People details expose roles and enabled state for inspection; role changes and account enable/disable controls are not part of the accepted People module. Admin performs editorial work using the existing chapter lifecycle. The separate Editor portal remains deferred.

Phase 2 Admin scope does not include payment-provider integration, real-money settlement, or general financial analytics.

---

# 23. Platform Currency and Early Access

Platform currency and chapter access are part of the Phase 2 platform functionality.

The intended system may support:

- Reader currency balances.
- Currency transactions.
- Currency purchases.
- Chapter purchases.
- Early Access.
- Locked chapters.
- Access validation.
- Purchase history.

The exact pricing, currency conversion, purchase rules, refunds, and author revenue calculations must be maintained in dedicated financial specifications.

Do not treat previously discussed coin prices or revenue-sharing percentages as final policy unless separately confirmed.

---

# 24. Support Author

Support Author is intended to provide a mechanism through which readers can financially support authors.

The public page may initially be informational.

The eventual functionality may connect:

- Reader payments or platform currency.
- Author attribution.
- Financial records.
- Royalty and revenue calculations.
- Author earnings.

The precise transaction and revenue-sharing rules remain to be finalized.

---

# 25. Features Intentionally Deferred

The following are not part of the immediate Author Portal MVP:

- Author self-service novel registration.
- Author-side source chapter editing.
- Internal private messaging.
- Author publication controls.
- Editor publication controls.
- Reader membership.
- Advertising.
- Rolling ad wall.
- Reader badges.
- Direct GPT API integration (initial integration is Phase 3 under DEC-037; further automation may continue in Phase 4).
- Dedicated Editor portal/workflow (Phase 4).
- Genre metadata and catalogue genre filtering (Phase 4).
- Advanced real-time communication.
- Dedicated search infrastructure.
- Unnecessary distributed infrastructure.

Some of these features are planned for later phases.

Their exclusion from the current MVP is intentional.

---

# 26. Feature Specification and Implementation Rules

When implementing a feature:

1. Identify the business module responsible for it.
2. Define its user roles and permissions.
3. Define the expected workflow.
4. Define validation and business rules.
5. Define API responsibilities.
6. Define data ownership.
7. Identify dependencies on other modules.
8. Define acceptance criteria.
9. Implement the smallest complete version that satisfies the requirement.
10. Test the feature.
11. Update implementation documentation.

Do not implement a feature merely because it appears in this document.

Confirm its phase, priority, and current scope first.

---

# 27. Instructions for AI Assistants

Any AI assistant working on Sea of Tales must:

- Read this document before implementing a business feature.
- Read the relevant module and architecture documentation.
- Verify actual implementation in the repository.
- Distinguish planned functionality from implemented functionality.
- Respect module ownership.
- Respect role-based permissions.
- Preserve source material.
- Avoid granting authors or editors publication authority without explicit approval.
- Avoid treating AI output as automatically approved.
- Keep financial operations traceable.
- Avoid expanding the MVP with unrelated functionality.
- Update this document when approved feature requirements change.

If a requirement is unclear, identify the ambiguity and ask for clarification rather than inventing a business rule.
