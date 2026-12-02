# Sea of Tales — Project Master Document

**Document purpose:** This document provides the overall project context and acts as the primary starting point for developers and AI assistants working on Sea of Tales.

**Project:** Sea of Tales  
**Website:** https://seaoftales.com  
**Repository:** SeaOfTales (monorepo)  
**Architecture direction:** Modular Monolith  
**Current development phase:** Phase 3 — Business, Infrastructure and Launch
**Phase 2 status:** Functionally complete and signed off (1 December 2026)
**Current focus:** Phase 3 planning and execution; production readiness is not implied by Phase 2 sign-off

---

# 1. Project Overview

Sea of Tales is intended to become a professional, official web novel translation and publishing platform.

It is not simply a novel-reading website. It is a publishing ecosystem connecting:

- Original authors and publishers.
- Translators.
- Editors and proofreaders.
- Readers.
- Platform administrators.

The platform aims to combine human editorial expertise with intelligent automation to produce high-quality, consistent translations while providing a good reading experience.

The long-term objective is to establish a platform where licensed novels can be translated, edited, published, distributed, and monetized through a structured system.

Sea of Tales is an independent project. It is not simply an upgrade or replacement of Eastern Wordsmith.

# 2. Mission

Sea of Tales exists to become a professional official web novel translation and publishing platform that combines human expertise with intelligent automation to produce high-quality, consistent translations while providing a great reading experience.

The platform should support the complete lifecycle of licensed translated content, from acquiring publication rights to producing and distributing finished translations.

# 3. Core Product Philosophy

## 3.1 Human First

Artificial Intelligence assists people.

Artificial Intelligence does not replace editorial judgment.

Final publication is always a human decision.

## 3.2 Knowledge Driven

Every approved translation should improve the platform's accumulated knowledge.

Knowledge includes terminology, character information, locations, organizations, titles, style rules, translation memory, and world information.

Future translations should become more consistent because of previous work.

## 3.3 Single Source of Truth

Every piece of information should have one authoritative owner.

Examples:

- User data belongs to the User Module.
- Glossary and translation knowledge belong to the Knowledge Module.
- Novel metadata belongs to the Novel Module.
- Chapter source material belongs to the Chapter domain.

Modules should not create competing ownership of the same business data.

## 3.4 Automation over Repetition

Repetitive tasks should be automated when they can be automated safely.

Human effort should be focused on translation quality, editorial judgment, and creative work.

## 3.5 Build Once, Build Properly

The architecture should support long-term stability.

Implementation can evolve, but unnecessary rewrites should be avoided.

## 3.6 Deliberate Evolution

Sea of Tales will not adopt technologies merely because they are fashionable.

New technologies should be introduced only when they provide measurable improvements in:

- Maintainability.
- Performance.
- Reliability.
- Security.
- Development efficiency.
- Business value.

Architectural decisions should reduce long-term complexity rather than increase it.

## 3.7 Practical Development

Sea of Tales is being developed primarily by one developer.

The project must therefore prioritize:

- A practical and achievable MVP.
- Low operational costs.
- Familiar technologies where appropriate.
- Incremental implementation.
- Avoiding premature optimization.
- Avoiding unnecessary infrastructure and abstractions.

Long-term architectural quality is important, but it must not become an excuse for overengineering Version 1.

# 4. Business Model and Positioning

Sea of Tales is intended to operate as an official publishing and translation platform.

Unlike fan-translation websites, the platform is intended to work with appropriate rights holders and establish licensing or permission arrangements for the works it publishes.

Rights management, contracts, publisher relationships, royalties, and revenue distribution are therefore fundamental business concerns.

The platform is expected to support:

- Licensed novel publication.
- Translation production.
- Editorial workflows.
- Reader access.
- Chapter purchases and early access.
- Reader support for authors.
- Author compensation.
- Future membership and advertising systems.

The exact commercial model and revenue-sharing arrangements may evolve. Proposals discussed during planning should not automatically be treated as finalized business policies.

# 5. Intended User Roles

The platform is expected to support the following principal roles.

## 5.1 Reader

Readers browse novels, read chapters, maintain libraries, interact with content, and access paid or restricted chapters according to platform rules.

## 5.2 Author

Authors are content contributors associated with licensed novels.

They submit original source chapters and interact with the platform's editorial workflow.

Authors do not automatically become the owners or original publishers of novels registered on Sea of Tales.

## 5.3 Translator

Translators work on converting source material into the target language using the platform's translation workflow and accumulated knowledge.

## 5.4 Editor / Proofreader

Editors review translations, improve meaning and language quality, and approve editorial work.

## 5.5 Administrator

Administrators manage the platform, users, novels, chapters, permissions, publishing operations, and other administrative functions.

Administrators may require access to functions belonging to multiple roles.

# 6. Technology Direction

The following technologies represent the current architectural direction.

| Area | Technology / Decision | Status |
|---|---|---|
| Frontend | Next.js | Chosen |
| UI Framework | Tailwind | Preferred |
| Backend | Spring Boot | Chosen |
| Programming Language | Java | Chosen |
| Database | MySQL | Chosen |
| ORM | Hibernate / JPA | Chosen |
| API Style | REST | Chosen |
| Authorization | Role-Based Access Control | Chosen |
| Authentication | Spring Security-based solution | Direction |
| Repository | Git | Existing |
| Repository Strategy | Monorepo | Chosen |
| Build Tool | Maven | Chosen |
| Frontend Package Manager | npm | Preferred |
| Containerization | Docker | Existing experience |
| CI/CD | Jenkins | Existing experience |
| CDN / DNS | Cloudflare | Existing experience |

Some infrastructure decisions remain open and should be evaluated when implementation or deployment requirements justify them.

These include:

- Google Login.
- Redis or another caching solution.
- Search implementation.
- Background job infrastructure.
- Object storage.
- Reverse proxy and production web server.
- Crash reporting.
- Email delivery provider.
- Advanced monitoring.
- Real-time communication.
- Feature flags.

Do not introduce these technologies merely because they appear in a conventional technology stack checklist.

# 7. Architecture Direction

Sea of Tales follows a Modular Monolith architecture.

The backend is intended to be a single Spring Boot application divided into clearly separated business modules.

The frontend is an independent Next.js application.

The frontend and backend communicate through REST APIs.

The platform uses one MySQL database initially.

Deployment is intended to use Docker.

The backend should maintain clear module boundaries even though the modules run within one application.

Microservices are not part of the current plan.

# 8. Repository Strategy

**Repository type:** Monorepo.

The repository is intended to contain:

- `backend/` — Spring Boot application.
- `frontend/` — Next.js application.
- `mobile/` — Future mobile application skeleton.
- `docs/` — Project documentation.

The monorepo provides:

- One source of truth.
- Coordinated development.
- Shared documentation.
- Unified version history.
- Simpler CI/CD.
- Consistent architectural decisions.

Frontend, backend, and future mobile applications may still be deployed independently.

# 9. Business Modules

The intended business domains include:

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

These represent business capabilities, not necessarily the exact current source-code package names.

A new top-level module should be introduced only when it represents a genuinely separate business domain.

# 10. Infrastructure Systems

Infrastructure systems support the business modules.

The broader infrastructure requirements include:

- Frontend.
- Backend.
- Database.
- Authentication.
- Authorization.
- Caching.
- Reverse proxy.
- Containerization.
- CI/CD.
- Backup and disaster recovery.
- Monitoring.
- Logging.
- Crash reporting.
- Email delivery.
- Payment gateway.
- Object storage.
- CDN.
- Security.
- Scheduling.
- Configuration management.
- API documentation.
- Testing.
- AI integration.

Not all these systems need dedicated third-party services or technologies in Version 1.

Existing capabilities should be reused where practical.

# 11. Translation Philosophy

The translation pipeline is one of the central capabilities of Sea of Tales.

Its intended workflow is:

Author / Source Material
    ↓
Knowledge Retrieval
    ↓
Prompt Builder
    ↓
Translation
    ↓
Post Processing
    ↓
Formatting
    ↓
Validation
    ↓
Editor Review
    ↓
Publication
    ↓
Knowledge Update

The platform is responsible for managing the workflow and maintaining translation quality.

The language model is replaceable.

The translation pipeline is not.

The initial implementation proves the workflow using manually operated external AI tools. Direct AI API integration is deferred to a later phase.

# 12. Development Roadmap

Sea of Tales follows four major development phases.

## Phase 1 — Translation Foundation

**Goal:** Build and prove the internal translation and terminology pipeline.

The system should be capable of taking source material through translation preparation, terminology handling, human review, and creation of a finalized translated chapter.

The actual AI translation may be performed manually outside the platform.

The phase includes:

- Novel and chapter management.
- Source material storage.
- Translation instructions.
- Terminology management.
- Relevant terminology retrieval.
- Translation prompt construction.
- External AI response handling.
- Response parsing.
- Validation.
- Formatting.
- New terminology review.
- Translation editing.
- Final chapter edition creation.
- Translation workflow state management.

It does not require:

- Direct GPT API integration.
- Public reader functionality.
- Author accounts.
- Reader accounts.
- Comments.
- Subscriptions.
- Advertising.
- Production hosting.
- Business registration.
- Author licensing.

**Outcome:** Sea of Tales can reliably produce a finalized translated chapter through its internal translation pipeline.

**Status: COMPLETE.**

## Phase 2 — Platform Development

**Goal:** Turn the translation foundation into a complete usable platform for readers, authors, editors, and administrators.

This is the application-building phase.

The platform should provide the interfaces, workflows, permissions, and functionality required by its different users.

It includes:

- Identity and access.
- Public website.
- Reader functionality.
- Author functionality.
- Admin-led editorial operations through the established chapter lifecycle. A dedicated Editor portal/workflow is deferred to Phase 4.
- Administrative functionality.
- Platform currency.
- Chapter purchases.
- Early Access.
- Support Author.
- Essential SEO.
- Security.
- Performance optimization.
- Caching where justified.
- Sitemap.
- Essential platform functionality.

The platform should become functionally complete without requiring the full production business and infrastructure setup.

The following are intentionally outside Phase 2:

- Production VPS deployment.
- Production CI/CD.
- Production backups.
- Business registration.
- Author acquisition.
- GPT API integration.
- Payment-provider business setup.
- Advertising.
- Reader membership.

**Outcome:** Sea of Tales becomes a complete functional platform that is ready to be operated as a service, although it does not necessarily need to be publicly launched yet.

**Status: FUNCTIONALLY COMPLETE AND SIGNED OFF (1 DECEMBER 2026).**

**Phase 2 sign-off update (1 December 2026):** The Phase 2 public website,
Reader, Author Portal, accepted Admin scope, and Platform Fundamentals are
functionally complete and signed off. Final English, Korean, and Japanese
Author Portal browser acceptance and final CSRF browser verification are
recorded in the project task history. This sign-off does not claim production
deployment or commercial launch readiness. See `DEVELOPMENT_STATUS.md` for
acceptance limitations, deferred performance work, and Phase 3 prerequisites.

## Phase 3 — Business, Infrastructure and Launch

**Goal:** Turn the completed platform into a legally, commercially, technically, and operationally functioning service.

This phase includes:

### Business

- Register Sea of Tales appropriately.
- Establish payment-receiving capability.
- Establish author payment capability.
- Set up business email.
- Establish the operational identity needed for author and publisher relationships.

### Content and Licensing

- Begin author and publisher outreach.
- Establish licensing and permission workflows.
- Acquire the initial catalogue.
- Target at least ten novels for the initial launch catalogue.

### Translation Automation

Integrate an AI provider through an API.

The existing Phase 1 translation pipeline should be reused.

The intended change is:

Manual copy → External AI → Manual paste

becoming:

Sea of Tales → AI API → Existing parser → Validation → Terminology review → Editor → Final chapter edition

The objective is to automate the existing workflow, not rebuild it.

### Production Infrastructure

- Production CI/CD.
- Production configuration.
- Backups.
- Image and object storage where required.
- Monitoring.
- VPS.
- Domain.
- SSL and security configuration.
- Production deployment.
- Production testing.
- Operational readiness.

**Outcome:** Sea of Tales becomes an operationally established service with licensed initial content, automated translation capability, production infrastructure, and a live deployment.

**Status: NEXT (planning/execution not yet started).**

## Phase 4 — Monetization, Automation and Growth

**Goal:** Improve revenue, reader retention, and platform capabilities after the service is live.

This phase includes:

- Advertising.
- Ad provider integration.
- Rolling ad wall.
- Reader badges.
- Reader membership and subscriptions.
- Additional monetization experiments.
- Reader-retention features.
- Further automation and platform improvements.
- Dedicated Editor portal/workflow (deferred from Phase 2).
- Genre metadata and catalogue genre filtering (deferred from Phase 2).

**Outcome:** Sea of Tales evolves into a more sustainable and automated platform.

**Status: NOT STARTED.**

# 13. Public Website Page Inventory

The following is the planned public-facing page structure.

## Core Discovery

1. Home — `/`
2. Novels — `/novels`
   - Search.
   - Sorting.
   - Genre filters (deferred; not part of Phase 2).
   - Language filters.
   - Status filters.
   - Additional filters when justified.
   - An Updates view or filter may be incorporated into the Novels page rather than requiring a separate page.
3. Novel Page — `/novels/{novelId}` (numeric ID route)
4. Chapter Reader — `/novels/{novelId}/chapters/{chapterId}` (numeric ID route)

## Information Pages

5. About — `/about`
6. Contact — `/contact`
7. FAQ / Help — `/faq`
8. Terms of Service — `/terms`
9. Privacy Policy — `/privacy`
10. Copyright / Rights — `/copyright`
11. Content / Translation Policy — `/content-policy`

## Author Discovery

12. Authors — `/authors`
13. Author Page — `/authors/{slug}`

A public Series page is intentionally excluded for now.

Series functionality may be considered later if actual business or data-model requirements justify it.

## Reader / Platform Pages

14. Support Author — `/support-author`
15. Membership — Phase 4 planned feature; no current route is implied.

The Support Author page may initially be informational and later connect to the actual Support Author functionality and platform currency.

The Membership page is planned for the monetization stage and does not imply that membership is part of the current MVP.

# 14. Current Development Focus

The current development phase is Phase 3. Phase 2 is functionally complete and signed off; production deployment and commercial launch readiness remain separate Phase 3 work.

The Author Portal MVP has been implemented and tested.

The portal allows contracted authors to:

- Sign in.
- View assigned novels.
- View chapter progress.
- Submit original chapters for assigned novels.
- Track submission status.
- Use the portal in English, Japanese, or Korean according to their configured language preference.

Authors cannot self-register novels, assign themselves novels, edit submitted source chapters, edit translations, publish chapters, or control release schedules.

The detailed implementation status and remaining work must be maintained in `DEVELOPMENT_STATUS.md` and `NEXT_TASK.md`.

# 15. Important Project Constraints

The project is being developed primarily by one developer.

Development decisions must account for:

- Limited development time.
- Limited operational budget.
- The need to keep existing income-generating work operational.
- The need to avoid unnecessary complexity.
- The importance of delivering a usable platform incrementally.

Prefer the simplest solution that satisfies the actual requirement while preserving reasonable long-term maintainability.

Do not assume that every planned feature must be implemented immediately.

Do not confuse the long-term vision with the current MVP scope.

# 16. Instructions for AI Assistants

Any AI assistant working on Sea of Tales must:

1. Read this document before proposing architectural changes.
2. Read the Constitution and development rules.
3. Inspect the actual repository before making claims about implementation.
4. Distinguish confirmed decisions from proposals and unresolved questions.
5. Preserve existing application behavior unless a change is explicitly required.
6. Avoid unnecessary technologies and abstractions.
7. Follow the four-phase roadmap.
8. Never assume that a planned feature has already been implemented.
9. Never modify the database, Git state, or existing user work without authorization.
10. Update project documentation when significant decisions or implementation changes occur.

When documentation conflicts with the actual repository, report the discrepancy rather than silently assuming either source is correct.
