# DECISION_LOG.md

**Project:** Sea of Tales  
**Document Type:** Architecture and Product Decision Log  
**Purpose:** Preserve important project decisions and prevent accidental changes to established requirements.

---

## 1. About This Document

This document records significant decisions made during Sea of Tales planning and development.

It serves three purposes:

1. Preserve decisions across development sessions and AI assistants.
2. Explain why particular approaches were selected.
3. Identify unresolved decisions that must not be treated as finalized.

### Decision status

Each decision uses one of the following statuses:

- **Accepted:** Confirmed project decision.
- **Current Direction:** The selected approach, subject to implementation details.
- **Deferred:** Intentionally postponed.
- **Open:** Requires further discussion or a final decision.
- **Superseded:** Replaced by a later decision.

Do not change an accepted decision without explicit approval from the project owner.

---

# 2. Product and Business Decisions

## DEC-001: Sea of Tales Is an Independent Platform

**Status:** Accepted

Sea of Tales is an independent project, not simply an upgrade or replacement of Eastern Wordsmith.

Eastern Wordsmith may continue operating independently while Sea of Tales is developed.

**Reasoning:**

Sea of Tales has a broader business and technical purpose. It is intended to become an official novel translation and publishing platform with its own rights agreements, author relationships, editorial workflows and reader experience.

---

## DEC-002: Official Publishing and Licensing Are Core Requirements

**Status:** Accepted

Sea of Tales is intended to publish officially authorized translations.

Rights agreements, contracts, publisher relationships and permissions are fundamental parts of the business model.

**Consequences:**

- A novel must have appropriate authorization before being registered for official publication.
- Rights management cannot be treated as an optional feature added after launch.
- The platform must eventually support the commercial relationships involved in publishing licensed works.

---

## DEC-003: Human Editorial Judgment Remains Essential

**Status:** Accepted

AI assists the translation process but does not replace human editorial judgment.

**Reasoning:**

AI-generated translations can contain inaccuracies, inconsistencies and formatting problems.

The platform must preserve human review and approval as part of its publishing workflow.

**Consequences:**

- AI output is not automatically approved for publication.
- Editors and proofreaders retain their respective responsibilities.
- Publication remains subject to the established approval process.

---

## DEC-004: Authors Submit Already-Published Source Chapters

**Status:** Accepted

Authors are expected to submit source chapters that have already been published in their original language.

The Author Portal is not intended to function as an online manuscript editor or original publishing platform.

**Consequences:**

- Authors submit raw source content through a form.
- Authors do not create novels themselves.
- Authors do not directly publish chapters.
- Authors do not control release schedules.

---

## DEC-005: Administrators Control Novel Registration and Assignment

**Status:** Accepted

An administrator registers a novel after the necessary rights agreement or authorization has been obtained.

Administrators assign novels to authors.

Authors cannot independently create novels or claim ownership of platform titles through the Author Portal.

**Reasoning:**

Novel registration is connected to licensing and publishing permissions. It must remain under administrative control.

---

## DEC-006: Authors Do Not Control Publication

**Status:** Accepted

Authors cannot independently release, schedule or publish chapters.

Publication policies and release timing remain under administrative or management control.

Authors may submit content and follow its progress, but submission does not grant publication authority.

---

## DEC-007: Author-Editor Communication Will Initially Use Chapter-Level Instructions and Email

**Status:** Accepted

The initial communication approach consists of:

- Chapter-level instructions and feedback within the relevant workflow.
- Email for direct communication between authors and editors.

An internal private messaging system is not currently planned.

**Reasoning:**

A dedicated messaging system would introduce additional development and maintenance work without being essential to the initial platform.

---

## DEC-008: Author Portal Must Support Non-English-Speaking Authors

**Status:** Accepted

The initial Author Portal languages are:

- English.
- Japanese.
- Korean.

Localization must cover the complete author workflow, including shared navigation, validation, status messages and error handling.

The interface must be usable by authors who cannot understand English.

---

# 3. Architecture Decisions

## DEC-009: Use a Modular Monolith

**Status:** Accepted

The backend follows a modular monolith architecture.

A single Spring Boot application contains independently organized business modules.

**Reasoning:**

The project is primarily developed by one developer with limited resources.

A modular monolith provides separation of responsibilities without introducing the operational complexity of microservices.

**Consequences:**

- Modules own their business logic and data.
- Modules communicate through appropriate public services.
- Modules should not directly access another module's repositories.
- Microservices are not part of the current architecture.

---

## DEC-010: Use a Monorepo

**Status:** Accepted

The project uses a single Git repository containing separate application areas.

The recorded structure includes:

- `backend/`
- `frontend/`
- `mobile/`

The backend and frontend remain independently deployable.

The mobile directory is a reserved application area and does not imply that a complete mobile application currently exists.

---

## DEC-011: Backend Uses Spring Boot and Java

**Status:** Accepted

The backend technology choices are:

- Spring Boot.
- Java.
- Maven.
- Hibernate/JPA.
- MySQL.
- Spring Security.
- REST APIs.

These choices build on the developer's existing experience and provide a familiar development environment.

---

## DEC-012: Frontend Uses Next.js and React

**Status:** Accepted

Next.js was selected as the frontend framework, replacing the previous JSP-based frontend direction.

**Reasoning:**

The project benefits from React-based development and server-side rendering capabilities.

The frontend and backend are separate applications communicating through REST APIs.

---

## DEC-013: Tailwind CSS Replaced Bootstrap

**Status:** Accepted

Tailwind CSS is the selected frontend styling framework.

Bootstrap was initially considered because of existing familiarity, but the project changed direction to Tailwind CSS before active development began.

**Consequences:**

- Use Tailwind CSS for new frontend styling.
- Follow the existing Tailwind component and styling conventions.
- Do not introduce Bootstrap into the project without explicit approval.

This decision supersedes the earlier Bootstrap consideration.

---

## DEC-014: Use MySQL as the Primary Database

**Status:** Accepted

MySQL is the selected relational database.

Hibernate/JPA is used for ORM and persistence.

**Consequences:**

- Java entities represent the application's persistence model.
- Database schema changes must be managed carefully.
- Database migrations must preserve existing data.
- Database-specific behavior should be considered when testing.

---

## DEC-015: Use REST for Frontend-Backend Communication

**Status:** Accepted

The Next.js frontend communicates with the Spring Boot backend through REST APIs.

A separate API gateway is not currently required.

---

## DEC-016: Use Role-Based Access Control

**Status:** Accepted

The platform uses RBAC to manage permissions.

The principal roles are:

- Admin.
- Author.
- Editor / Proofreader.
- Reader.

An administrator may perform operations across the platform according to the established permission model.

Authorization must be enforced by the backend, not merely through frontend visibility.

---

## DEC-017: Keep the Architecture Practical

**Status:** Accepted

The project prioritizes a lean, maintainable implementation over unnecessary architectural sophistication.

Technologies such as microservices, Kubernetes, API gateways, message brokers and dedicated search infrastructure should only be introduced when an actual requirement justifies them.

**Reasoning:**

The project has limited development resources and must remain manageable for a solo developer.

---

# 4. Translation and Knowledge Decisions

## DEC-018: The Translation Pipeline Must Be AI-Provider Independent

**Status:** Accepted

The translation workflow must not depend on a single AI provider.

The system should be able to integrate or replace AI providers without redesigning the entire translation pipeline.

**Reasoning:**

AI services, models, pricing and capabilities change over time.

The platform should retain control over its translation workflow independently of the provider.

---

## DEC-019: Establish the Translation Workflow Before Direct AI API Integration

**Status:** Accepted

Phase 1 established the translation-management workflow without requiring direct AI API integration.

External AI tools could be used manually while the platform handled the surrounding workflow.

Direct API integration is planned for Phase 3.

**Reasoning:**

This allowed the essential translation process to be developed and tested without making the project dependent on API integration from the beginning.

---

## DEC-020: Formatting Should Be Deterministic

**Status:** Accepted

Formatting and structural validation should be handled through deterministic system logic wherever possible.

Translation itself is probabilistic and requires editorial judgment.

**Consequences:**

- The system should validate formatting rules consistently.
- Formatting should not depend unnecessarily on an AI model.
- AI-generated content must be validated before moving forward.

---

## DEC-021: Knowledge Is a Core Platform Asset

**Status:** Accepted

The platform must accumulate reusable translation knowledge.

The planned knowledge categories include:

- Characters.
- Skills and abilities.
- Locations.
- Organizations.
- Titles.
- Glossary terms.
- Translation memory.
- Style rules.
- World information.

Knowledge should improve consistency across chapters.

Novel-specific knowledge is an important part of the translation process.

---

## DEC-022: Human Review Is Required Before Publication

**Status:** Accepted

Translation output must pass through the appropriate editorial workflow before publication.

The system may automate repetitive work, but it must not bypass required human approval.

---

# 5. Development and Infrastructure Decisions

## DEC-023: Use Docker for Containerization

**Status:** Current Direction

Docker is part of the planned development and deployment environment.

However, Docker availability must be verified in the actual development environment.

The absence of a running Docker daemon must not be treated as a reason to replace the existing development database setup.

---

## DEC-024: Use Git for Source Control

**Status:** Accepted

Git is the project's source control system.

Existing changes must be preserved.

AI coding assistants must not reset, clean, stash, discard, stage, commit or push changes without explicit authorization.

---

## DEC-025: Use Jenkins for CI/CD

**Status:** Current Direction

Jenkins is the existing CI/CD technology familiar to the developer.

Production CI/CD setup is planned for Phase 3.

The exact production pipeline configuration remains subject to implementation and verification.

---

## DEC-026: Use Cloudflare for DNS and CDN

**Status:** Current Direction

Cloudflare is the selected service for DNS and CDN-related functionality.

The exact production configuration should be finalized during launch preparation.

---

## DEC-027: Keep Infrastructure Lean During MVP Development

**Status:** Accepted

Do not introduce infrastructure components merely because they are common in larger applications.

Potential components such as Redis, message queues, dedicated search engines and object storage should be introduced only when the application demonstrates a need for them.

---

## DEC-028: Use a Versioned Database Migration Strategy

**Status:** Current Direction

Database schema changes should be versioned and traceable.

The project's existing migration approach should be followed.

Do not assume a migration has been applied simply because its migration file exists.

Do not modify an already-applied migration to change its behavior.

---

# 6. Product and Feature Decisions

## DEC-029: Public Novel Catalogue and Reader Pages Are Essential

**Status:** Accepted

The public platform must provide an accessible novel catalogue and chapter reading experience.

The planned essential public pages include:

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
- Author profiles.
- Support Author.
- Membership information.

A separate series page is not currently required.

---

## DEC-030: Reader Library and Engagement Features Belong to Phase 2

**Status:** Accepted

The reader experience is part of the Phase 2 platform.

Planned functionality includes:

- Reader accounts.
- Profiles.
- Personal library.
- Bookmarks.
- Comments.
- Reactions.
- Chapter access restrictions.
- Early Access.

The implementation should prioritize essential functionality rather than unnecessarily elaborate social features.

---

## DEC-031: Platform Currency and Early Access Are Part of the Planned Business Model

**Status:** Current Direction

Sea of Tales has a planned internal currency and early-access system.

The previously discussed pricing direction included:

- $1 = 80 coins.
- 450 coins for $5.
- 1,000 coins for $10.
- Early-access chapters costing approximately 8–9 coins.
- A planned membership providing daily coins and additional benefits.

These figures represent the recorded pricing direction, not necessarily finalized production pricing.

Do not hardcode them as permanent business rules without confirmation.

---

## DEC-032: Author Payment and Revenue Tracking Are Important

**Status:** Accepted

Author compensation and financial traceability are important business requirements.

The platform is intended to support author payments and revenue sharing.

Financial records must remain auditable.

Transaction history must not be silently overwritten.

Exact royalty percentages, payout rules and commercial arrangements must follow approved agreements rather than AI assumptions.

---

## DEC-033: Memberships and Advertising Are Deferred to Phase 4

**Status:** Accepted

Advertising and membership monetization are planned for Phase 4.

They should not delay the implementation of the essential publishing and reading workflows.

---

# 7. Roadmap Decisions

## DEC-034: Development Follows Four Phases

**Status:** Accepted

The project follows this roadmap:

| Phase | Objective |
|---|---|
| Phase 1 | Translation Foundation |
| Phase 2 | Platform Development |
| Phase 3 | Business and Launch |
| Phase 4 | Monetization, Automation and Growth |

The detailed scope is maintained in `PROJECT_MASTER.md` and `DEVELOPMENT_STATUS.md`.

Do not move features between phases without an explicit decision.

---

## DEC-035: Phase 1 Must Establish the Workflow Before Platform Expansion

**Status:** Accepted

The translation foundation was completed before expanding into the public platform.

This established the central operational workflow before building the surrounding reader, author and administrative experiences.

---

## DEC-036: Phase 2 Prioritizes a Functional Platform

**Status:** Accepted

Phase 2 aims to produce a usable platform for readers, authors, editors and administrators.

The objective is a functional platform ready for operation, not necessarily a publicly launched production service.

Business registration, licensing acquisition and production launch preparation belong to Phase 3.

---

## DEC-037: Initial GPT API Integration Is Planned for Phase 3

**Status:** Accepted

The detailed roadmap places initial direct GPT API integration in Phase 3.

Phase 4 may continue expanding translation automation and improving AI-assisted workflows.

This distinction should be preserved when interpreting the roadmap.

## DEC-038: Preserve Comment Reports When Comments Are Deleted

**Status:** Accepted

Deleting a comment or its reply thread removes the comment records and associated
votes, but retains CommentReport records and their status and resolution data.
Admin report details must remain available after deletion and must clearly mark
the original comment context as unavailable. The report's stored comment ID is
retained; the original comment text and author are not reconstructed.

This preserves moderation records without introducing soft deletion or a schema
change.

---

# 8. Open and Deferred Decisions

The following items have not been established as final decisions in the recorded planning.

AI assistants must not invent final answers for them.

| ID | Topic | Status | Notes |
|---|---|---|---|
| OPEN-001 | Authentication provider | Open | Google Login was considered if it can be implemented without unnecessary cost. |
| OPEN-002 | Cache infrastructure | Deferred | Redis or another cache should be considered only when required. |
| OPEN-003 | Search infrastructure | Open | A custom database-backed search may be sufficient initially. |
| OPEN-004 | Message queue | Deferred | No message broker has been selected. |
| OPEN-005 | Background scheduling | Open | Scheduling requirements need to be evaluated against actual release workflows. |
| OPEN-006 | Object storage | Deferred | Introduce when file storage requirements justify it. |
| OPEN-007 | Reverse proxy | Open | Nginx or an equivalent solution may be needed for deployment. |
| OPEN-008 | Email delivery provider | Open | Spring Boot can integrate email delivery, but a provider may be required. |
| OPEN-009 | Payment integration | Open | Razorpay was preferred, but final integration and business arrangements require confirmation. |
| OPEN-010 | Analytics configuration | Open | Google Analytics is familiar, but final implementation requirements need confirmation. |
| OPEN-011 | Crash reporting | Open | Evaluate if it provides sufficient value for the project's scale. |
| OPEN-012 | Configuration management | Open | Separate application configuration, secrets and business-controlled settings appropriately. |
| OPEN-013 | Final royalty rules | Open | Must be determined through business agreements. |
| OPEN-014 | Final membership pricing | Open | Previously discussed pricing is provisional. |
| OPEN-015 | Production backup and recovery | Open | Production requirements must be finalized before launch. |
| OPEN-016 | Mobile application | Deferred | The repository has a mobile directory, but mobile development is not an immediate priority. |

An open decision should only become accepted after the project owner confirms the approach.

---

# 9. Decision Change Procedure

When a new decision changes an existing one:

1. Identify the existing decision ID.
2. Explain why the change is necessary.
3. Record the new decision.
4. Mark the old decision as superseded.
5. Update the relevant project documentation.
6. Check whether the change affects existing code or data.
7. Identify migration or compatibility requirements.
8. Obtain approval before implementing consequential changes.

Do not silently delete historical decisions.

The purpose of this log is to preserve the reasoning behind the project's evolution.

---

# 10. Final Principle

Sea of Tales should evolve deliberately.

Established decisions should remain stable unless there is a clear reason to change them.

New technologies and features should be adopted when they provide measurable value, not simply because they are available or popular.

The goal is a maintainable, reliable and commercially viable platform that a solo developer can realistically build and operate.
