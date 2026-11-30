# Existing repository audit

Inspected repository: https://github.com/dharaneesh-veeramani2005/CampusIQ-Cloud

Baseline: `main`, commit `2e0e7cdc24ec3dba447b618d111ca711fdd2d60d`. Inspection date: 26 November 2026.

The Git tree contained exactly seven files: `.gitignore`, `package.json`, `pnpm-lock.yaml`, `next.config.mjs`, `tsconfig.json`, `postcss.config.mjs`, and `components.json`. It had no Java source, Maven/Gradle build, frontend pages/components, database schema, tests, documentation or deployment scripts. Only `main` was advertised by the remote.

The package manifest declared Next.js, React, TypeScript, UI components and AI SDK dependencies. A dependency declaration is not an implemented feature. `next.config.mjs` ignored TypeScript build errors. There was no runnable application to baseline-test. The résumé's descriptions were not treated as source-code evidence.

| Capability | Baseline | This implementation |
|---|---|---|
| Java/Spring Boot backend | Absent | Controllers, services, repositories, JPA entities, validated request DTOs, response DTOs, errors |
| Authentication | Absent | BCrypt, signed JWTs, expiry, active-account validation, password change and revocation |
| Permissions | Absent | Role checks plus course ownership and enrollment checks |
| Academic database | Absent | Flyway migration with 12 normalized domain tables |
| Role dashboards | Absent | Responsive HTML/CSS/JavaScript connected to the backend |
| Admin workflows | Absent | People, account status, departments, courses, offerings, enrollment, oversight |
| Faculty workflows | Absent | Class sessions, attendance, assignments, submission grading and assessments |
| Student workflows | Absent | Own attendance, assignments, submissions, marks and feedback |
| Performance model | Absent | Reproducible logistic training and Java inference; synthetic demo labeled |
| Attendance risk and recommendations | Absent | Explicit rules, separate from machine learning |
| Delivery | Absent | Docker, MySQL Compose, EC2/RDS infrastructure and runbook, CI, tests |

All application functionality is newly developed. The original configuration-only
upload remains available in Git history at the baseline commit. Unused Next.js,
React, Tailwind, TypeScript and AI SDK configuration/dependencies were removed
from the working tree on 28 November 2026 to match the implemented Java stack.
The supported frontend is `backend/src/main/resources/static`, and
`backend/pom.xml` is the build entrypoint. Optional root npm commands now invoke
Maven/Java and do not require npm dependency installation.

Direct JDBC reporting is implemented in `JdbcAcademicReportRepository` and
serves `/api/reports/academic`, used by Learning analytics and its CSV export.
Academic CRUD still uses JPA/Hibernate. This is a hybrid persistence design,
not a claim that every database operation uses handwritten JDBC.

No pre-existing application logic was removed. Changes are on
`feature/campusiq-application`. AWS resources are described but not created.
