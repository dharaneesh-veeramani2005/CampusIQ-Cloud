# Verification report

Verified on 28 November 2026 against `feature/campusiq-application`.

## Observed results

| Check | Result | Scope |
|---|---|---|
| Maven `verify`, full JDK 21 and Maven 3.9.9 | PASS | 32 Java tests; application JAR packaged with Java 17 target |
| Python training tests | PASS | 2 tests covering invalid data and student-disjoint evaluation |
| Frontend JavaScript syntax | PASS | `app.js` and `workspace.js` |
| HTTP smoke test | PASS | 73 checks against the H2 demo database with the demo model disabled |
| JDBC reporting | PASS | Role scoping, prepared parameters, aggregate accuracy and missing-data handling |
| Browser workflows | INCOMPLETE | Upgraded login page previously loaded in the cloud browser; authenticated/mobile workflows remain pending |
| MySQL acceptance test | NOT RUN in this continuation | No MySQL server or Docker runtime available |
| AWS deployment | NOT RUN | Infrastructure templates exist; live deployment is not claimed |

The Java suite contains 29 application integration tests and 3 prediction tests,
with zero failures, errors or skipped tests. The build required a complete JDK;
the environment's initial Java installation lacked compiler support files.
The downloaded JDK used the environment's existing certificate truststore for
Maven dependency resolution, without disabling TLS verification.

The HTTP test run `A6FAA027` exercised accounts, catalog, enrollment, attendance,
assignments, grading, records, insights, private tasks, class-scoped notices,
personal read status, archive permissions, agenda and JDBC reporting. It also
checked role boundaries, ownership, atomic attendance rollback, duplicate
records, stale edits, grade bounds, disabled accounts and token revocation.

## Direct JDBC evidence

`JdbcAcademicReportRepository` executes a parameterized SQL query through
`JdbcTemplate`. The authenticated user ID controls the report's scope. Dates and
IDs are bound parameters; caller-supplied role/user query parameters cannot widen
access. Pre-aggregating child tables avoids multiplying attendance and grade
counts. The tests compare the report against known seeded results and existing
insight calculations, including null values for missing data.

Learning analytics and its CSV export consume `/api/reports/academic`.
Academic CRUD continues to use JPA/Hibernate with the same configured datasource.

## Reproduction

```bash
mvn -B -f backend/pom.xml verify
python -m unittest discover -s ai -p 'test_*.py' -v
node --check backend/src/main/resources/static/app.js
node --check backend/src/main/resources/static/workspace.js
```

For a disposable H2 HTTP test, start the server in one terminal:

```bash
java -jar backend/target/campusiq-1.0.0.jar --spring.profiles.active=demo --app.allow-demo-model=false
```

Then run in another terminal:

```bash
python scripts/smoke.py --admin-email admin@campusiq.local --admin-password 'CampusDemo!2026'
```

The model override matches the smoke test's expectation that no performance
model is configured. It does not establish MySQL compatibility. Initial login
retries handle the brief interval between health startup and bootstrap-account
commit. Invalid credentials still fail after at most five attempts.

## Repository evidence and limits

The remote check on 28 November returned only `main` at
`2e0e7cdc24ec3dba447b618d111ca711fdd2d60d`, the original configuration-only upload.
Unused Next.js/React/TypeScript/Tailwind/AI SDK configuration was removed from
this source revision. The root npm scripts are optional Java/Maven shortcuts.
Remote publication must be verified separately; a local commit is not proof
that GitHub main has changed.

Run the HTTP tests against actual MySQL and complete the browser workflows
before claiming those environments are verified. GitHub Actions defines a MySQL
acceptance job, but its presence is not evidence that hosted CI has run.
The AWS templates and runbook do not prove a live EC2/RDS deployment. The demo
performance model uses synthetic training data, not validated student outcomes.

## AI learning coach verification — 2026-11-29

- Maven verify: 36 Java tests passed (32 integration and 4 prediction tests), no failures or errors.
- Python model pipeline: 2 tests passed. app.js, workspace.js and coach.js syntax checks passed.
- Added checks cover coach ownership, authentication, invalid/missing/out-of-range scenario values, finite model inputs, no writes during simulation, missing baseline handling, and probability-difference arithmetic.
- Cloud-browser desktop verification: Admin login, coach navigation, 95% attendance / 95% assessment / 100% submissions simulation. Synthetic model output changed from 10.7% to 4.3% (−6.4 percentage points). Switching to an enrollment without records showed missing data and blank scenario inputs.
- Final JavaScript stale-response guard is included in the repackaged JAR. A later form edit clears an old result and prevents an in-flight result being shown for changed inputs.
- No external AI API, chatbot, real-data model validation, new MySQL acceptance run or AWS deployment was performed. Mobile coach layout was not browser-tested.
