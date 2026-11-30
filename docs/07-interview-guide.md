# CampusIQ technical interview preparation

Use this guide after running the application yourself. Explain what exists in the source and what you have personally verified. Do not claim that AWS deployment or real-world model validation occurred merely because configuration files exist.

## Two-minute presentation

“CampusIQ Cloud is a student management application for administrators, faculty and students. Its goal is to bring academic administration into one role-based workspace.

I began by inspecting the repository and found that it contained frontend configuration but no application source. The developed version uses Java and Spring Boot, MySQL, REST APIs and a responsive web dashboard.

The backend follows controller, service and repository layers. Controllers validate request DTOs, services apply business rules and authorization, and Spring Data JPA manages persistence. The database separates a course from its semester offering and connects students through enrollments. That lets attendance, assignments and academic records stay attached to the correct class.

Security combines BCrypt password hashing with short-lived JWTs. Role checks protect administrator functions, and ownership checks ensure faculty can modify only assigned classes and students can see only their own records. Logout and password changes invalidate existing tokens through an account token version.

Administrators manage accounts, departments, courses and enrollment. Faculty record attendance, create assignments and grade work. Students submit assignments and review their progress and feedback.

The machine-learning component is a trainable logistic performance-risk model. The demo uses synthetic data and is labeled accordingly. Attendance thresholds and study recommendations are transparent rules, not falsely described as AI.

The project includes integration tests, real-HTTP acceptance tests, browser checks, and deployment preparation for EC2 and RDS. A major lesson was that passing in-memory database tests is not enough: the MySQL run exposed a check-constraint difference, which we corrected. My next production steps would be operational monitoring, load testing and validation using authorized historical academic data.”

Adjust the last paragraph to the test report and your own actual deployment experience. Do not claim sole authorship of work you cannot explain; describe your use of AI assistance honestly if asked.

## Explain the architecture in 30 seconds

“The browser sends JSON to REST controllers. Spring Security authenticates the token before controller execution. DTO validation rejects malformed inputs. Services check ownership and apply business rules inside transactions. Repositories read and write JPA entities in MySQL. Explicit response DTOs keep database internals and password hashes out of the API. A single application serves both the frontend and API.”

Point to `AcademicController`, `AcademicService`, `AccessService`, `AttendanceRepository`, `Attendance`, and `Requests.AttendanceWrite` while explaining one attendance request end to end.

## Explain the database in 30 seconds

“Users store authentication identity. Students and faculty have separate profiles linked one-to-one with users. Departments own courses; offerings represent a course taught by a faculty member in a term and section. Enrollments resolve the many-to-many relationship between students and offerings. Attendance links an enrollment to a class session. Assignments belong to an offering, and submissions link assignments to enrollments. Unique constraints prevent duplicate enrollments and duplicate attendance rows.”

## Java questions and short answers

1. **What is a class and an object?** A class defines structure and behavior; an object is an instance. `Student` is a class; one persisted student is an object.
2. **What is encapsulation here?** Entities use private fields with accessors, and services control valid changes. Access modifiers alone do not enforce academic rules; service validation also matters.
3. **What is abstraction?** Repositories expose operations such as `findById` while hiding SQL generation and database access details.
4. **Where is inheritance used?** Entities inherit their ID, creation timestamp and version from `BaseEntity`. This is shared persistence state, not a claim that a student “is a” course.
5. **Overloading versus overriding?** Overloading uses the same method name with different parameter lists. Overriding supplies a subclass implementation of an inherited method with a compatible signature. A different method name is neither.
6. **What does a constructor do?** It initializes a new object. Its name matches the class and it has no return type. Constructor injection supplies service dependencies.
7. **Why use records for DTOs?** Java records provide concise immutable data carriers with generated accessors, equality and constructors. JPA entities still need their own persistence lifecycle.
8. **Why use `List`, `Set` and `Map`?** Lists hold ordered responses; a set detects duplicate enrollment IDs in one attendance batch; maps hold bounded login-limiter state.
9. **Checked versus unchecked exceptions?** Checked exceptions must be caught or declared. Runtime exceptions are unchecked. Spring transactions normally roll back for unchecked exceptions; business failures here use runtime exceptions.
10. **Why avoid `==` for boxed IDs?** Two `Long` objects can have equal values without being the same reference. Use `.equals` or explicitly compare primitive `long` values.
11. **Why use `LocalDate` and `LocalDateTime`?** A class date and due date are calendar dates. Submission timestamps follow a documented UTC convention. Timezone ambiguity must be resolved consistently at the API boundary.
12. **Streams versus loops?** Streams are useful for transformations and filtering; explicit loops are clearer for a transactional batch with multiple validations and writes.

## Spring Boot and persistence

1. **Why Spring Boot?** It simplifies configuration, dependency management and embedded-server packaging. It does not remove the need for explicit authorization and domain rules.
2. **What is dependency injection?** The framework provides dependencies instead of services creating repositories themselves. Constructor injection makes required dependencies explicit.
3. **Why separate controller, service and repository?** HTTP parsing, business rules and persistence change for different reasons and can be tested separately.
4. **JPA versus Hibernate?** JPA is the persistence specification; Hibernate is the provider implementing it. Spring Data builds repository abstractions on top.
5. **What does `@Transactional` do?** It defines a transaction boundary. A failed attendance batch rolls back instead of leaving a half-updated register.
6. **What is lazy loading?** Associated entities are loaded when needed. DTO mapping occurs inside the service transaction because open-in-view is disabled.
7. **What is the N+1 query problem?** Loading a list and then an association per row creates many queries. The current small-cohort analytics have room for aggregate queries and fetch optimization; do not claim that all N+1 cases are eliminated.
8. **Why DTOs instead of returning entities?** DTOs control exposed fields, avoid recursive entity serialization, and separate API shape from database structure.
9. **Bean validation versus business validation?** Bean validation checks shape and ranges. Services check relationships, ownership and constraints such as grade ≤ assignment maximum.
10. **Why Flyway?** Versioned migrations make schema changes explicit and repeatable. `ddl-auto=validate` catches mismatch rather than silently altering production schema.
11. **What is optimistic locking?** A version column detects a conflicting update. Grades also require the version the reviewer saw; a stale request gets 409.
12. **What is a global exception handler?** `@RestControllerAdvice` maps failures to predictable HTTP problem responses without exposing stack traces.

## REST questions

1. **What makes an API RESTful?** Resource-oriented URLs, standard HTTP methods and status codes, explicit representations and independently authenticated requests. This implementation uses pragmatic command endpoints for login and logout.
2. **POST versus PUT?** POST creates a subordinate resource or performs an operation. PUT replaces/upserts a known resource, such as a student's submission or an attendance batch.
3. **Is every PUT here strictly idempotent?** The logical submission content is upserted, but timestamps/versions can change on repetition. Explain that distinction rather than claiming byte-for-byte idempotence.
4. **401 versus 403?** 401 means authentication is missing or invalid; 403 means the authenticated user lacks access.
5. **Why return 409?** The request conflicts with state: a duplicate enrollment, deletion of referenced records, or a stale grade version.
6. **How do you prevent mass assignment?** Use explicit request DTOs, reject unknown JSON fields and never bind client JSON directly onto a JPA entity.
7. **How would you version the API?** Introduce `/api/v2` or a documented media-type strategy for breaking changes, keep old behavior during migration and test compatibility. This version currently uses `/api` without version negotiation.
8. **Why no CORS configuration?** Frontend and API share an origin. Separate origins would require a narrowly scoped CORS policy.

## SQL questions

1. **Primary key versus foreign key?** A primary key identifies a row; a foreign key ensures a reference points to an existing row.
2. **Why normalize?** Keep facts with their owners so changing a course name does not require updating every attendance row.
3. **How is many-to-many modeled?** `enrollments` connects students and offerings and has a unique composite key on those references.
4. **INNER JOIN versus LEFT JOIN?** INNER JOIN includes only matches. LEFT JOIN preserves left-side records with no match, useful for students without submissions.
5. **What is an index tradeoff?** Faster eligible reads and lookups at the cost of storage and write maintenance. Verify with `EXPLAIN` rather than adding indexes blindly.
6. **What are ACID properties?** Atomicity, consistency, isolation and durability. The attendance batch is a practical atomicity example.
7. **Why not store attendance percentage?** It is derived from records and can become stale. Calculate it consistently or maintain a deliberate aggregate with an update strategy.
8. **Why use `NULLIF` in a percentage query?** It prevents division by zero and preserves “no data” rather than presenting misleading 0%.
9. **Why can H2 tests pass while MySQL fails?** SQL dialects, constraints, collations and transaction behavior differ. The MySQL acceptance test caught a cross-column check-constraint declaration.
10. **How would you find duplicate enrollments?** Group by `offering_id, student_id` and use `HAVING COUNT(*) > 1`; the unique constraint should prevent those rows in normal operation.

## AWS EC2 and RDS questions

1. **What is EC2?** A virtual server on which the Java application and reverse proxy can run.
2. **What is RDS?** A managed relational database service that handles infrastructure tasks such as automated backups and managed maintenance; application schema and access design remain your responsibility.
3. **Why private RDS?** The database needs connections from the application, not the public Internet. Its security group allows 3306 only from the app security group.
4. **Why Nginx?** It terminates HTTPS, forwards requests to a loopback Java port and applies request-size and login-rate controls.
5. **How are secrets handled?** Environment configuration is provisioned privately with restrictive permissions; credentials are not in Git. An institution can use a secret manager to distribute and rotate that configuration.
6. **How do you verify RDS TLS?** Use `sslMode=VERIFY_IDENTITY` and the trusted RDS CA bundle. `REQUIRED` encrypts but does not establish endpoint identity.
7. **Is the architecture highly available?** No. The reference stack is single-instance and single-AZ RDS. Multi-AZ RDS and multiple app instances behind an ALB would be further work.
8. **How would you recover?** Restore an RDS snapshot/point-in-time backup into a separate database, verify it, and switch configuration deliberately. Test restores before an incident.
9. **Have you deployed this project?** Answer from your own experience. “Deployment files are prepared, but I have not deployed this version to AWS” is accurate until you actually do so.

## Authentication and security questions

1. **Authentication versus authorization?** Authentication establishes identity; authorization decides what that identity can access.
2. **Is a JWT encrypted?** This JWT is signed, not encrypted. Its claims are readable, so no secrets belong inside it.
3. **Why hash passwords?** Authentication needs verification, not recovery. BCrypt includes a salt and work factor and is intentionally expensive.
4. **Why role checks are insufficient?** Two students have the same role but must not read each other's records. Object ownership/enrollment checks prevent that.
5. **How does logout work with JWTs?** This implementation increments a server-side account token version and rejects older versions. It intentionally performs an account lookup for each authenticated request.
6. **Where is the frontend token stored?** Memory only. A page refresh signs the user out. This reduces persistence but does not make XSS harmless; escaping and CSP are still needed.
7. **Why disable CSRF here?** The API accepts explicit bearer headers and does not authenticate with cookies. If the design changes to cookies, enable a suitable CSRF strategy.
8. **How is brute force limited?** A bounded single-instance limiter checks account/IP attempts, and Nginx adds an IP limit. A distributed deployment needs shared state.
9. **What happens when faculty are reassigned?** Authorization checks the current offering owner in the database. The prior instructor's token alone does not preserve access.
10. **What security features remain?** SSO/MFA, recovery workflows, comprehensive audit trails, penetration testing, centralized rate limiting and operational alerting are not completed features.

## AI questions

1. **Which part is genuinely ML?** The logistic model learns coefficients from labeled data and performs inference. CRUD, attendance thresholds and rule-based study tips are not ML.
2. **Why logistic regression?** It is a small interpretable baseline for a binary outcome and is easy to train, evaluate and serve without an additional online Python service.
3. **How did you prevent leakage?** The trainer splits by student ID; the data-collection contract requires features before the final outcome. Automated grouping alone cannot prove temporal correctness.
4. **What does 70% accuracy mean?** Only performance on held-out synthetic observations in the included demo. It is not evidence about real students.
5. **What metrics besides accuracy?** Baseline accuracy, precision, recall, Brier score and a confusion matrix; later add prospective and subgroup evaluation and a calibration assessment.
6. **What happens with missing data?** The API returns an unavailable prediction with a reason. It does not fill in a misleading zero risk.
7. **How do you deploy a model?** Train offline, review its data and metrics, version the coefficients, supply `MODEL_PATH`, and restart the service. Inference runs locally in Java.

## Concrete challenges and solutions

| Challenge | Implemented response | Evidence to show |
|---|---|---|
| Repository description did not match files | Inspected Git tree and explicitly distinguished baseline from new work | `docs/01-audit.md` |
| Same-role users could otherwise access peers | Role checks plus ownership and enrollment checks | `AccessService` and negative authorization tests |
| Duplicate attendance or enrollment | Database composite unique constraints and API conflict responses | Migration and duplicate tests |
| A bad attendance row could partially save a batch | Service transaction validates and commits as a unit | Real-HTTP rollback assertion in `scripts/smoke.py` |
| Old tokens could survive account changes | Account token version checked on each request | Password-change, logout and disable tests |
| Two reviewers could overwrite a grade | Entity version plus expected client version | Stale-grade 409 test |
| In-memory tests hid a SQL difference | Ran a real MySQL migration and corrected a cross-column CHECK | MySQL acceptance result |
| AI could be overstated without training data | Labeled synthetic model, no production prediction by default | Model report, UI provenance and inference tests |

## Technical mock interview

Practise answering each in 60–90 seconds, then open the relevant source to demonstrate it.

1. Trace one student login from form submission to JWT validation on a later request.
2. Show why student A cannot retrieve student B's marks even if A knows the ID.
3. Why is an offering separate from a course? What breaks without that distinction?
4. What happens if an attendance batch contains a valid student and one from another class?
5. Show the behavior of an expired token and a stale grade update.
6. Explain the submission-deadline timezone and where it is enforced.
7. What fails if a department is deleted while it still has students?
8. Which dashboard queries would you optimize for 50,000 students, and how would you measure the improvement?
9. How would you add weighted assessments without silently changing existing averages?
10. Explain precisely what was trained, what was evaluated and which claims you cannot make about the model.
11. Sketch a multi-instance AWS deployment and identify which current components need to change.
12. Pick a failing test you encountered and explain the root cause and fix.

## HR mock interview

1. **Tell me about yourself.** Connect your AI and Data Science studies, Java/SQL skills, and this project to the role. Keep personal history relevant.
2. **Why did you choose this project?** Explain the academic workflow problem and why clear permissions and reliable records matter.
3. **What was your contribution?** State the parts you designed, implemented, tested and understood, including where tools or collaborators helped.
4. **Describe a challenge.** Use Situation → Task → Action → Result. The MySQL migration difference is a concrete example; avoid fabricated business metrics.
5. **What would you improve?** Choose one measured limitation, such as analytics query scaling or real-data model validation, and explain a practical next step.
6. **How do you respond to feedback?** Give a real example of changing a design or test after evidence showed a problem.
7. **How do you learn a new technology?** Describe reading official documentation, building a small example, testing assumptions and applying it to one module.
8. **Why should we hire you?** Emphasize clear fundamentals, willingness to learn, honesty about limits and the ability to explain working code.
9. **Are you comfortable with different technologies or teams?** Answer honestly and support it with examples from Java, SQL, frontend and cloud preparation.
10. **Do you have questions for us?** Ask about mentoring, code review, testing practices and the type of first project a junior engineer would own.

## JDBC implementation to explain

"My application uses Spring Data JPA for academic CRUD and Spring JDBC for
reporting. The Learning analytics screen calls a REST endpoint backed by
JdbcTemplate. Its SQL joins students, courses and enrollments with pre-aggregated
attendance, assessments and submissions. Dates and user IDs are bound parameters.
The query restricts students to their own records and faculty to their classes.
The frontend exports the permitted report as CSV."

Source: `backend/src/main/java/com/campusiq/repository/JdbcAcademicReportRepository.java`.
Do not describe this as raw DriverManager-based DAO code: Spring manages the
connection pool, statements and result-set cleanup. AWS files prepare EC2/RDS
deployment; no completed live deployment is claimed.
