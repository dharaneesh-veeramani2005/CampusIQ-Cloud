# CampusIQ Cloud

A cloud-ready student management application with separate Admin, Faculty and Student workspaces. Java + Spring Boot + JDBC + MySQL + REST APIs + JWT + a responsive HTML/CSS/JavaScript frontend.

**Repository status:** the original `main` commit contained seven configuration files and no application source. The working application in `backend/`, its database, frontend, tests, AI pipeline and documentation are newly implemented. Unused Next.js/React/TypeScript configuration has been removed. The optional root npm scripts now invoke the Java application; no frontend framework dependencies are required. See [the audit](docs/01-audit.md).

## Implemented technology stack

| Technology | Concrete implementation |
|---|---|
| Java / Spring Boot | `backend/pom.xml`, controllers, services and security |
| JDBC | `JdbcAcademicReportRepository` uses parameterized SQL through `JdbcTemplate`; Learning analytics and CSV export use this report |
| JPA / Hibernate | Transactional academic CRUD and domain relationships |
| MySQL | Connector/J, Flyway migrations, Compose and production datasource configuration |
| HTML / CSS / JavaScript | Responsive role dashboards in `backend/src/main/resources/static` |
| AI / ML | Python logistic model training and Java inference; demo model uses synthetic data |
| AWS EC2 / RDS | Infrastructure templates and deployment runbook; live deployment not performed |

## Start the local demo

Install **JDK 21** (Java 17+ is supported by the compiled application) and **Maven 3.9+**. Ensure `JAVA_HOME` points to a full JDK, not a JRE.

From the repository root:

```bash
mvn -f backend/pom.xml clean verify
java -jar backend/target/campusiq-1.0.0.jar --spring.profiles.active=demo
```

Open **http://localhost:8080**. The demo uses an in-memory H2 database; restarting resets its data. It needs no MySQL server, Node installation, cloud account or AI API key.

| Role | Email | Local-demo password |
|---|---|---|
| Admin | `admin@campusiq.local` | `CampusDemo!2026` |
| Faculty | `faculty@campusiq.local` | `CampusDemo!2026` |
| Student | `student@campusiq.local` | `CampusDemo!2026` |

Additional `faculty2@campusiq.local` and `student2@campusiq.local` accounts support ownership tests. **Never use the demo profile or its credentials on an Internet-facing deployment.** The normal configuration creates no demo accounts.

Windows PowerShell uses the same Maven and Java commands. You can also import `backend/pom.xml` into IntelliJ IDEA or Eclipse and run `CampusIqApplication` with the `demo` Spring profile.

If you receive “release version not supported,” check both `java -version` and `mvn -version`, and install a full JDK. If port 8080 is busy, append `--server.port=8081` and open that port instead. Downloading Maven dependencies requires network access.

## Modern workspace

The dashboard now includes a private task planner, a combined assignment/task calendar, scoped announcements with personal read status, learning analytics with CSV export, keyboard search (Ctrl/Cmd+K), and light/dark mode. These features use real authenticated APIs. See [the workspace upgrade](docs/09-workspace-upgrade.md).

## AI learning coach

Open **AI learning coach** in the sidebar. Select an enrollment, inspect the current logistic-regression prediction, compare changes to individual inputs, and run a hypothetical attendance / assessment / submission scenario. Inference runs locally in Java; no API key or external AI provider is needed. Simulations never change academic records. Students see only their enrollments; faculty see only assigned classes.

The bundled model uses synthetic demonstration data. Probabilities and one-input comparisons are illustrative, not validated student outcomes or causal explanations. Next-step guidance uses rules and is labeled separately; this is not a generative chatbot. See [AI implementation](docs/05-ai.md).

## What you can do

* **Admin:** create student/faculty accounts; update names and disable access; maintain departments and courses; create semester offerings, assign faculty, enroll students, and monitor academic progress.
* **Faculty:** view assigned classes and rosters; create sessions and mark attendance; create/update assignments; read and grade submissions; record assessments; review student insights.
* **Student:** view enrolled classes, own attendance, assignments, grades and feedback; submit or replace ungraded work before its deadline; review study suggestions and model status.
* **Every role:** change password and sign out. Both actions revoke existing tokens; tokens also expire after 20 minutes. Tokens are held only in browser memory, so reloading requires sign-in.

Try a complete workflow: sign in as Faculty → create an assignment → sign in as Student and submit → sign in as Faculty and grade → sign in as Student and inspect Academic records. Admin can add a new department, people, course, class offering and enrollment through the interface.

## Database and persistent local setup

The production database is MySQL. The initial SQL migration is [V1__academic_schema.sql](backend/src/main/resources/db/migration/V1__academic_schema.sql). It creates users, profiles, departments, courses, offerings, enrollments, sessions, attendance, assignments, submissions and academic records, with foreign keys and unique constraints.

For a persistent local MySQL environment, configure the variables in [the deployment guide](docs/06-deployment.md) and run:

```bash
docker compose up --build -d
```

Alternatively, create a MySQL database and supply `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` before running the JAR **without** the demo profile. Example local URL: `jdbc:mysql://localhost:3306/campusiq?sslMode=REQUIRED&connectionTimeZone=UTC`. The first start creates one administrator; use the UI to create academic data. Use verified TLS and separate migration credentials for RDS, as documented.

## AI, accurately described

The ML feature is a trained logistic performance-risk model with an offline Python training pipeline and Java inference. The included model was trained on **synthetic demonstration data** and is labeled accordingly in the API and UI. Production returns “no model configured” until a historical model is supplied. Attendance-risk thresholds and personalized study suggestions are transparent rules, not machine learning.

See [AI implementation and validation](docs/05-ai.md) for input requirements, train/test separation, metrics, limitations and real-data training instructions. No real student dataset or production prediction accuracy is claimed.

## Tests

```bash
mvn -f backend/pom.xml verify
python -m unittest discover -s ai -p 'test_*.py' -v
node --check backend/src/main/resources/static/app.js
node --check backend/src/main/resources/static/workspace.js
```

The Java suite checks validation, roles, ownership, unique/FK constraints, attendance calculations, assignment grading, stale updates, password changes, disabled accounts, JWT expiry/tampering/audience and model behavior.

`scripts/smoke.py` runs real HTTP checks against a disposable MySQL-backed server. `scripts/browser-smoke.cjs` exercises the three role interfaces at desktop and mobile sizes using Playwright. The test script comments explain browser prerequisites. GitHub Actions defines Java/Python checks and a MySQL service acceptance job; a workflow file alone is not evidence that remote CI has run.

Read [the verification report](docs/08-verification.md) for observed results and remaining limits.

## Deployment and documentation

| Document | Contents |
|---|---|
| [01 · Audit](docs/01-audit.md) | Existing files versus newly developed functionality |
| [02 · Architecture](docs/02-architecture.md) | Layers, folder paths, security choices and scaling limits |
| [03 · Database](docs/03-database.md) | Entity relationships, normalization, constraints and SQL examples |
| [04 · REST API](docs/04-api.md) | Every endpoint, input shape, access policy and error contract |
| [05 · AI](docs/05-ai.md) | Model training, evaluation, inference, provenance and honest limitations |
| [06 · Deployment](docs/06-deployment.md) | Docker, EC2, private RDS, TLS, secrets, operations and recovery |
| [07 · Interview guide](docs/07-interview-guide.md) | Two-minute presentation, technical answers, challenges and mock interviews |
| [08 · Verification](docs/08-verification.md) | Checks actually run and what remains unverified |
| [09 · Workspace upgrade](docs/09-workspace-upgrade.md) | Planner, calendar, announcements, analytics, search and themes |

AWS deployment files include a Dockerfile, CloudFormation infrastructure, systemd service, Nginx configuration, RDS CA import script and database-user provisioning SQL. **They prepare deployment; they do not mean a live AWS instance has been created.**

This is a functional application foundation with explicit operational limits. It does not yet include password recovery, SSO/MFA, full audit trails, file uploads, multi-campus tenancy or high-availability infrastructure. Large-scale query/load testing and historical-model validation remain necessary before a real institutional rollout.
