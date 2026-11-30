# Architecture and design decisions

CampusIQ is a modular monolith: one deployable Java application with separately organized responsibilities. This is appropriate for a student project and a small institution because it avoids service discovery, distributed transactions and multiple infrastructure stacks while retaining clear boundaries.

```mermaid
flowchart TD
    B["Browser: role dashboards"] --> N["Nginx: HTTPS"]
    N --> S["Spring Security: JWT and role checks"]
    S --> C["Controllers: routes and validated DTOs"]
    C --> A["Account and administration services"]
    C --> W["Academic services and ownership checks"]
    C --> I["Insight service"]
    A --> R["JPA repositories"]
    W --> R
    I --> R
    R --> D["MySQL on private RDS"]
    I --> M["Local logistic model inference"]
    T["Offline Python training"] --> M
```

## Request lifecycle in plain language

A faculty member submits attendance. Spring Security validates the token's signature, issuer, audience, expiry and the account's current token version. The controller validates the JSON shape. `AcademicService` loads the session and `AccessService` checks that the instructor owns its course offering. It checks every enrollment belongs to that offering, then saves the complete batch inside one transaction. Any invalid entry rolls the entire batch back. JPA repositories perform persistence; the database enforces unique attendance per session and enrollment. Errors are returned as consistent problem JSON.

The frontend is served from the same origin as the REST API. This avoids cross-origin configuration, a separate Node server and duplicated deployment complexity. It uses native HTML forms, a modal dialog, CSS Grid and plain JavaScript. No external fonts, analytics, CDNs or AI API keys are required. User text is escaped before it reaches HTML. The Content Security Policy disallows inline JavaScript.

## Folder map

| Location | Responsibility |
|---|---|
| `backend/pom.xml` | Build, versioned Spring Boot dependency management |
| `backend/src/main/java/com/campusiq/domain` | Persistent entities and enums |
| `.../repository` | Spring Data JPA database access |
| `.../dto/Requests.java` | Validated immutable request records |
| `.../dto/Views.java` | Explicit response records and entity-to-DTO mapping |
| `.../service/AuthService.java` | Login, password hashing, signed tokens and revocation |
| `.../service/AccessService.java` | Shared ownership and enrollment authorization |
| `.../service/AdminService.java` | Accounts, catalog, offerings and enrollment |
| `.../service/AcademicService.java` | Attendance, assignments, submissions, grading and records |
| `.../service/InsightService.java` | Derived academic statistics and labeled rules |
| `.../service/PredictionService.java` | Model validation and local inference |
| `.../config` | Security, bootstrap and profile-specific configuration |
| `.../web` | REST controllers and exception mapping |
| `backend/src/main/resources/db/migration` | Versioned SQL schema |
| `backend/src/main/resources/static` | Complete responsive frontend |
| `backend/src/test` | Integration and model-contract tests |
| `ai` | Training, synthetic generator, evaluation and tests |
| `scripts` | HTTP and browser acceptance tests |
| `deploy` | Container, systemd, Nginx, RDS TLS and infrastructure |
| `docs` | Audit, design, API, operations and interview explanations |

## Security choices

* Three server-enforced roles. There is no public registration or request-controlled administrator role.
* Admins create student and faculty accounts; the initial administrator is bootstrapped only into an empty database. Demo users exist only in the explicit `demo` profile.
* BCrypt cost 12. Passwords are at least 12 characters and no more than BCrypt's 72 UTF-8-byte limit.
* HS256 tokens use a required random secret of at least 32 bytes, issuer `campusiq`, audience `campusiq-web` and a 20-minute lifetime. A real deployment must generate a secret; length alone does not ensure entropy.
* Tokens are kept in browser memory. Reloading requires sign-in. No authentication cookies or localStorage token persistence are used, so the bearer-only API disables CSRF. If cookie authentication is introduced, this choice must change.
* Logout and password changes increment an account token version, invalidating **all** its existing tokens. Disabling a user does the same. This is deliberate server-side revocation and therefore not a completely stateless authentication system.
* Data access follows the current offering/faculty assignment, not a stale assignment in a JWT.
* Tokens and password hashes never appear in academic response DTOs. A token is returned only at successful authentication.
* A bounded login limiter is in memory; Nginx adds an IP limiter. Use a shared limiter when running multiple instances. A secure password reset/email workflow, SSO and MFA are future work, not implemented claims.
* Users are disabled instead of deleted to retain history. Related catalog records cannot be deleted when referenced; foreign-key conflicts return HTTP 409.
* JPA versions protect concurrent updates. Client-supplied expected versions are additionally checked for user updates and submission grades.

## Deliberate scope and scaling limits

This is a tested functional foundation, not a claim of enterprise certification. The account directory is paginated; course lists, profile selectors and analytics currently load all visible records. Analytics intentionally use straightforward repository queries; large cohorts need aggregate queries, pagination, batch fetching and query-count/load tests. The supplied single EC2/RDS topology is not highly available. Full audit trails, password recovery, email delivery, student file uploads, timetables, fee management, multi-institution tenancy, SSO/MFA and operational alerting integrations are not implemented.

Submissions are text, up to 10,000 characters. Avoid accepting arbitrary executable files without a separate storage, malware-scanning and authorization design. Faculty reassignment is supported; changing the identity of an existing course offering is rejected to preserve history.

## Official references used

* https://docs.spring.io/spring-boot/3.5/system-requirements.html
* https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
* https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/securing-mysql-connections.html
* https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/ssl-certificate-rotation-mysql.html

## Direct JDBC report path

`Learning analytics / CSV → AcademicReportController → AcademicReportService
→ JdbcAcademicReportRepository → JdbcTemplate → HikariCP → MySQL Connector/J`.

The report repository executes a parameterized aggregate SQL query. It separates
read-heavy reporting from JPA-managed transactional CRUD. Both paths use the same
configured datasource and schema. H2 is used only in the explicit demo/test
profile. Date cutoffs use UTC, and role restrictions are enforced inside the SQL
query from the authenticated principal.
