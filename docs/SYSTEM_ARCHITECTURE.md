# Sea of Tales — System Architecture

**Document purpose:** Define the architectural direction, technology choices, module boundaries, and infrastructure principles of Sea of Tales.

**Architecture style:** Modular Monolith  
**Repository strategy:** Monorepo  
**Backend:** Spring Boot / Java  
**Frontend:** Next.js / React / TypeScript / Tailwind CSS  
**Database:** MySQL  
**API:** REST

---

# 1. Architecture Overview

Sea of Tales uses a Modular Monolith architecture.

The backend is a single Spring Boot application containing independently organized business modules.

The frontend is a separate Next.js application.

The frontend communicates with the backend through REST APIs.

The system initially uses a single MySQL database.

The applications are intended to be containerized using Docker.

The architecture should provide clear internal boundaries without introducing the operational complexity of microservices.

## 1.1 High-Level Architecture


                   USERS
                     |
                     |
              Next.js Frontend
          React + TypeScript + Tailwind
                     |
                     |
                  REST API
                     |
                     |
             Spring Boot Backend
                     |
       +-------------+-------------+
       |             |             |
    User Module  Novel Module  Chapter Module
       |             |             |
       +-------------+-------------+
                     |
             Other Business Modules
                     |
                     |
                MySQL Database


This is a conceptual architecture. Actual module names, packages, and dependencies must be verified against the repository.

2. Repository Architecture
Repository type: Monorepo.

The repository is intended to contain:
SeaOfTales/
│
├── backend/
│
├── frontend/
│
├── mobile/
│
└── docs/


2.1 Backend
Contains the Spring Boot application.

Responsibilities:
- Business logic.
- Authentication and authorization.
- Data persistence.
- API endpoints.
- Validation.
- Translation workflow.
- Administrative operations.
- Financial operations.
- Background processing.
2.2 Frontend
Contains the Next.js application.

Responsibilities:
- Public website.
- Reader interface.
- Author portal.
- Editor interface.
- Administrative interface.
- Client-side interactions.
- Server-side rendering where appropriate.
- Communication with backend REST APIs.
2.3 Mobile
Reserved for a future mobile application.

It is not a current development priority.
2.4 Documentation
Contains architectural documentation, feature specifications, development rules, decisions, and handover information.
3. Technology Stack
The following represents the current technology direction.
Component	Technology	Decision
Frontend Framework	Next.js	Chosen
Frontend Library	React	Used through Next.js
Frontend Language	TypeScript	Chosen
UI / CSS Framework	Tailwind CSS	Chosen
Backend Framework	Spring Boot	Chosen
Backend Language	Java	Chosen
Database	MySQL	Chosen
ORM	Hibernate / JPA	Chosen
API Style	REST	Chosen
Authentication	Spring Security-based	Direction
Authorization	RBAC	Chosen
Backend Build Tool	Maven	Chosen
Frontend Package Manager	npm	Preferred
Source Control	Git	Existing
Containerization	Docker	Existing experience
CI/CD	Jenkins	Existing experience
CDN / DNS	Cloudflare	Existing experience

Important frontend decision: Bootstrap was replaced by Tailwind CSS before actual Sea of Tales frontend development. Do not introduce Bootstrap into the project.
4. Frontend Architecture
4.1 Next.js
Next.js was selected as the frontend framework.

The main reasons were:
- React-based development.
- Server-side rendering support.
- Better control over rendering and routing.
- Suitable architecture for a content-heavy website.
- Improved SEO possibilities.
- A clear separation between frontend and backend.
The frontend is independent of the Spring Boot backend.

Next.js should communicate with the backend through defined APIs rather than directly accessing backend database entities or repositories.
4.2 React
React is the component-based UI foundation provided through Next.js.

Reusable components should be used where they improve consistency and maintainability.

Avoid creating unnecessary abstractions for components that are only used once and have no meaningful reuse requirement.
4.3 TypeScript
TypeScript is the frontend programming language.

Use appropriate types for:
- API responses.
- Request payloads.
- Component properties.
- Shared frontend models.
- Application state.
Avoid using any unnecessarily.
4.4 Tailwind CSS
Tailwind CSS is the selected styling framework.


The decision was influenced by the need for precise control over:
- Responsive layouts.
- Component sizing.
- Spacing.
- Typography.
- Gradients.
- Interactive controls.
- Animations.
- Mobile behavior.
The previous JSP and Bootstrap approach imposed limitations on certain layout requirements, particularly responsive carousel proportions and precise component styling.

Tailwind provides greater control over the design without requiring the project to adopt another large component framework.

Do not install Bootstrap or introduce a competing CSS framework without an explicit architectural discussion.
5. Backend Architecture
5.1 Spring Boot
Spring Boot is the backend framework.

It provides:
- REST API development.
- Dependency injection.
- Security integration.
- Persistence integration.
- Validation.
- Transaction management.
- Background processing.
- Application configuration.
The backend should contain the business rules.

The frontend should not be treated as the authoritative enforcement layer for permissions, financial rules, or other critical business constraints.
5.2 Java
Java is the backend programming language.

The project uses Java because it is the developer's strongest existing ecosystem and integrates naturally with Spring Boot.
5.3 Hibernate / JPA
Hibernate/JPA is used for object-relational persistence.

Java entities represent the application's data model.

Repositories should remain within their owning modules.

Database access should be performed through the appropriate module's persistence layer.
6. Modular Monolith Design
Every business capability belongs to a clearly defined module.

A module owns its:
- Entities.
- Services.
- Repositories.
- DTOs.
- Validation.
- Business rules.
- Module-specific exceptions.
- Module-specific events where needed.
Modules communicate through public services or explicitly defined interfaces.

One module must not directly access another module's repositories.

This rule exists to prevent tightly coupled modules and preserve the ability to evolve the application.
6.1 Standard Module Structure
The intended standard structure is:
module/
│
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
├── mapper/
├── validator/
├── config/
├── event/
└── exception/


Not every module must contain every directory.

Do not create empty packages or unnecessary classes simply to make every module structurally identical.

Consistency is preferred, but practical requirements take precedence over ceremony.
6.2 Module Communication
Modules should communicate through public services.

For example:
- The Chapter Module may request novel information through the Novel Module's public service.
- The Payment Module may request user information through the User Module's public service.
- The Notification Module may receive events from other modules.
Direct cross-module repository access is prohibited by the architecture rules.
6.3 Database Ownership
The application initially uses one MySQL database.

Each business module owns its tables and persistence logic.

A shared database does not mean that every module can freely manipulate every table.

Database relationships and cross-module queries should respect module ownership.
7. Database Architecture
Database: MySQL
ORM: Hibernate / JPA

The database is the persistence layer for the application.

Java entities are the primary application model.

Schema changes should be managed through versioned migrations when the project's migration workflow is established.

Important principles:
- Avoid duplicate ownership of data.
- Preserve referential integrity.
- Use appropriate unique constraints.
- Validate business constraints in the application.
- Enforce critical invariants at the database level where appropriate.
- Avoid destructive schema changes without explicit review.
- Never assume that an existing development database can be recreated or discarded.
Financial records require additional safeguards and are covered in the financial architecture principles.
8. API Architecture
API style: REST.

The Next.js frontend communicates with Spring Boot through REST APIs.

API responsibilities include:
- Authentication.
- Authorization.
- Request validation.
- Response serialization.
- Error handling.
- Business operation execution.
API design should be consistent across modules.

Important principles:
- Use appropriate HTTP methods and status codes.
- Validate all untrusted input on the backend.
- Do not expose internal entities unnecessarily.
- Use DTOs for API boundaries.
- Enforce authorization on the backend.
- Return predictable error responses.
- Avoid duplicating business rules in frontend code.
OpenAPI / Swagger documentation is a planned development improvement.
9. Authentication and Authorization
9.1 Authentication
Spring Security is the intended security foundation.

Google Login was considered as a possible authentication option, subject to cost, implementation requirements, and further evaluation.

The final authentication provider and login strategy must be confirmed against the current implementation.
9.2 Authorization
Role-Based Access Control (RBAC) is the chosen authorization direction.

The platform has several user categories:
- Reader.
- Author.
- Translator.
- Editor / Proofreader.
- Administrator.
Actual roles and permissions must be defined according to feature requirements.

An administrator may need to perform operations normally associated with other roles.

Permissions must be enforced by the backend, not merely by hiding frontend controls.
10. Infrastructure Decisions
The following infrastructure decisions have different levels of maturity.
10.1 Existing or Selected
System	Current Direction
Source Control	Git
CI/CD	Jenkins
CDN / DNS	Cloudflare
Containerization	Docker
Uptime Monitoring	Uptime Robot
Analytics	Google Analytics
Payment Gateway	Razorpay
Logging	Existing custom logging system
SSL	Existing Cloudflare-based configuration
Security	Spring Security and CSRF protection

Existing capabilities should be evaluated before introducing replacements.

Their suitability for production must still be reviewed during Phase 3.
10.2 Deferred or Requires Further Evaluation
System	Current Position
Cache	Evaluate when performance requirements justify it
Redis	Not yet adopted
Search Engine	Begin with an application-level search solution if sufficient
Message Queue	Not currently required
Background Jobs	Use appropriate scheduling or background processing when needed
Object Storage	Introduce when media or storage requirements justify it
Reverse Proxy	Evaluate for separate Next.js and Spring Boot deployment
API Gateway	Not required currently
Container Orchestration	Not required currently
Crash Reporting	Evaluate later
Email Provider	Evaluate delivery requirements beyond Spring's email integration
Notifications	Build according to actual notification requirements
Image Processing	Only when required
PDF Generation	Not currently required
File Upload Library	Avoid unnecessary complexity for current upload requirements
Real-time Communication	Evaluate only when required
Feature Flags	Introduce only when useful
Advanced Rate Limiting	Implement according to security and traffic requirements

11. Scheduling and Background Processing
Scheduling and background jobs are related concepts.

A scheduled task runs according to a time-based trigger.

A background job is work performed outside the immediate request-response cycle.

Examples:
- Automatic chapter releases.
- Scheduled notifications.
- Periodic cleanup.
- Payment reconciliation.
- Maintenance tasks.
Spring scheduling may be sufficient for simple scheduled tasks.

A message queue is not simply a list describing the order in which functions execute. It is infrastructure for asynchronous communication and task processing between components or services.

Sea of Tales does not currently require a dedicated message queue.

Do not introduce one until there is a concrete requirement.
12. Caching
Caching is recognized as a potential performance improvement.

However, Redis has not been selected as a mandatory Version 1 dependency.

The initial approach should be:
1. Implement the required functionality correctly.
2. Identify actual performance bottlenecks.
3. Determine whether caching is appropriate.
4. Select the simplest suitable caching mechanism.
5. Introduce Redis only if its benefits justify the additional operational complexity.
Caching strategy belongs to the architecture and performance design. It is not a separate business module.
13. Search
A dedicated external search engine is not currently selected.

The initial search system may use MySQL capabilities and application-level search logic.

A more specialized search engine should be considered only if the requirements exceed what the existing database can handle effectively.

Search requirements should be based on actual platform needs, including:
- Novel title.
- Author.
- Genre.
- Language.
- Publication status.
- Other useful filters.
14. Email and Notifications
Spring Boot can integrate with email delivery services, but the framework itself is not an email delivery provider.

The platform should evaluate its actual email delivery requirements before selecting a provider.

Email is expected to support operational communication such as:
- Account-related messages.
- Author communication.
- Chapter status updates.
- Chapter release notifications.
- Important platform notices.
In-app notifications may be introduced where email alone is insufficient.

A separate real-time notification system is not currently required.
15. Payment Architecture
Razorpay is the selected payment gateway direction.

The Payment Module should own payment-related business operations.

Financial operations must be traceable.

Financial records must not be overwritten.

Transaction and revenue ledgers should preserve historical records and allow calculations to be reproduced.

Payment gateway integration, receiving arrangements, and production business setup belong to the appropriate roadmap phases.
16. Security Architecture
Security is a core requirement from the beginning.

The system should include:
- Authentication.
- Backend authorization.
- HTTPS.
- CSRF protection where applicable.
- Input validation.
- Secure session handling.
- Audit logging for important operations.
- Appropriate password and credential handling.
- Protection against unauthorized data access.
Existing Cloudflare SSL and Spring Security/CSRF experience should be considered, but production security must be reviewed against the final deployment architecture.

The application uses session-based authentication. Production must explicitly
activate the Spring `prod` profile; the repository's default profile is `dev`.
The secure, `SameSite`, and forwarded-proxy behavior of the session cookie must
be verified over the actual HTTPS deployment path. Local HTTP behavior and
automated tests do not establish production cookie attributes or proxy
security. These checks are Phase 3 deployment prerequisites and do not change
the completed Phase 2 application security work.
17. Backup and Disaster Recovery
A backup system is planned.

The existing backup approach and systems should be reused where appropriate.

Backup and disaster recovery include more than simply copying the database.

The production plan should consider:
- Database backups.
- Uploaded files and media.
- Configuration and deployment information.
- Backup retention.
- Restore procedures.
- Recovery testing.
Production backup infrastructure belongs primarily to Phase 3.

Do not introduce additional backup infrastructure for disposable development data without a practical reason.
18. Logging, Monitoring and Crash Reporting
The project already has experience with:
- Custom application logging.
- Uptime Robot.
- Google Analytics.
These should be evaluated before adopting replacements.

However, uptime monitoring, application logging, analytics, and crash reporting solve different problems.

They should not be treated as interchangeable.

Production readiness should include sufficient visibility into:
- Application availability.
- Backend errors.
- Frontend errors.
- Failed background operations.
- Important business operations.
- Security-related events.
Additional crash reporting or monitoring tools should be introduced when justified.
19. Documentation and Testing
Documentation is necessary for maintaining architectural consistency and enabling development across a growing codebase.

Planned documentation improvements include:
- Architecture documentation.
- Feature specifications.
- API documentation through OpenAPI / Swagger.
- Development setup instructions.
- Testing instructions.
- Operational documentation.
Testing should cover the appropriate layers:
- Unit tests.
- Integration tests.
- API tests.
- Frontend tests.
- Browser acceptance tests.
- Security-related tests.
Testing requirements should grow with the application without introducing unnecessary testing infrastructure.
20. AI Integration Architecture
The translation pipeline must remain independent of a specific AI provider.

The platform should treat AI providers as replaceable external services.

Direct AI API integration is intentionally deferred to Phase 3 under the current roadmap.

The Phase 1 translation workflow already establishes the internal processing stages.

Phase 3 should automate the external AI interaction while reusing the existing parsing, validation, formatting, terminology, and editorial workflow.

Changing AI providers should not require redesigning the translation pipeline.
21. Architectural Constraints
The following constraints are important:
1. Do not convert the backend into microservices without explicit architectural approval.
2. Do not introduce Bootstrap; Tailwind CSS is the selected frontend styling framework.
3. Do not introduce Redis merely because it is commonly used.
4. Do not add a message queue without an actual asynchronous processing requirement.
5. Do not create unnecessary infrastructure before production requirements are known.
6. Do not bypass module boundaries through direct cross-module repository access.
7. Do not move business rules into the frontend.
8. Do not duplicate ownership of business data.
9. Do not introduce technologies solely because they are fashionable.
10. Prefer incremental implementation and preserve the existing system.

22. Architectural Decision Authority
This document describes the current architectural direction.

It does not authorize an AI assistant or developer to independently change foundational decisions.

Any proposed change to the following should be discussed before implementation:
- Architecture style.
- Frontend framework.
- UI framework.
- Backend framework.
- Programming language.
- Database.
- ORM.
- Repository strategy.
- Module boundaries.
- Authentication and authorization design.
- Financial data architecture.
- Translation pipeline architecture.
When proposing a change, explain:
1. The problem with the current approach.
2. Why the change is necessary.
3. Available alternatives.
4. Development and operational costs.
5. Long-term consequences.
6. Migration impact.
The guiding principle is deliberate evolution, not technology adoption for its own sake.
