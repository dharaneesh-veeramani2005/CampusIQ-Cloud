# REST API and manual testing

Base path: `/api`. Send JSON with `Content-Type: application/json`. All routes require `Authorization: Bearer <accessToken>` except `POST /auth/login`. The exact response shapes are immutable records in `dto/Views.java`; no JPA entity is exposed directly.

## Authentication

| Method | Path | Behavior |
|---|---|---|
| POST | `/auth/login` | `{email,password}` → `{accessToken,expiresIn,user}` |
| GET | `/auth/me` | Current account without password hash |
| POST | `/auth/logout` | Revoke every existing token for this account; 204 |
| PUT | `/auth/password` | `{currentPassword,newPassword}`; revoke tokens; 204 |

## Administration (ADMIN only)

| Method | Path | Input / behavior |
|---|---|---|
| GET | `/admin/users?page=0&size=20` | Stable paginated account response; size 1–100 |
| POST | `/admin/users` | `{name,email,password,role,departmentId,identifier}`; role STUDENT or FACULTY; 201 |
| PUT | `/admin/users/{id}` | `{name,active,version}`; disable preserves history |
| GET | `/admin/students` | Student profiles, including profile ID and user ID |
| GET | `/admin/faculty` | Faculty profiles, including profile ID and user ID |
| GET/POST | `/admin/departments` | List / create with `{code,name}` |
| PUT/DELETE | `/admin/departments/{id}` | Update with `{code,name}` / delete if unreferenced |
| GET/POST | `/admin/courses` | List / create with `{code,name,credits,departmentId}` |
| PUT/DELETE | `/admin/courses/{id}` | Update / delete if unreferenced |
| POST | `/admin/offerings` | `{courseId,facultyId,term,section}`; 201 |
| PUT | `/admin/offerings/{id}` | Same shape; only faculty can change for an existing offering |
| DELETE | `/admin/offerings/{id}` | Delete only if no dependent data |
| POST | `/admin/offerings/{id}/enrollments` | `{studentId}` using student **profile** ID; 201 |
| DELETE | `/admin/enrollments/{id}` | Delete only if no dependent attendance, submissions or records |

POST catalog routes return 201 and created data. DELETE routes return 204. Cross-references and duplicates return 409. IDs for students/faculty profiles differ from user IDs; use the profile endpoints when enrolling or assigning instructors.

## Academic work

| Method | Path | Access and behavior |
|---|---|---|
| GET | `/dashboard` | Counts scoped to role and visible offerings |
| GET | `/offerings` | Admin: all; faculty: assigned; student: enrolled |
| GET | `/offerings/{id}/enrollments` | Admin/owning faculty: roster; student: only own enrollment |
| GET | `/offerings/{id}/sessions` | Visible class sessions |
| POST | `/offerings/{id}/sessions` | Admin/owning faculty; `{sessionDate,period}`; 201 |
| GET | `/sessions/{id}/attendance` | Admin/owning faculty: marked rows; student: own rows |
| PUT | `/sessions/{id}/attendance` | Admin/owning faculty; `{marks:[{enrollmentId,status}]}`; atomic batch; 204 |
| GET | `/offerings/{id}/assignments` | Assignments for a visible class |
| POST | `/offerings/{id}/assignments` | Admin/owning faculty; `{title,description,dueDate,maxScore}`; 201 |
| PUT | `/offerings/{id}/assignments/{assignmentId}` | Update with the same shape; existing grades constrain maxScore |
| DELETE | `/assignments/{id}` | Admin/owning faculty; rejected if submissions exist |
| PUT | `/assignments/{id}/submission` | Student only; `{content}`; own ungraded submission before deadline |
| GET | `/assignments/{id}/submissions` | Admin/owning faculty: all; student: own submission only |
| PUT | `/submissions/{id}/grade` | Admin/owning faculty; `{score,feedback,version}` |
| GET | `/enrollments/{id}/academic` | Admin/owning faculty or the enrolled student |
| PUT | `/enrollments/{id}/records` | Admin/owning faculty; `{assessment,score,maxScore}`; upsert by assessment name |
| GET | `/insights` | Academic signals for visible enrollments |
| GET | `/insights/{enrollmentId}` | One authorized enrollment's signals and model status |

Attendance status is PRESENT, ABSENT or EXCUSED. Session dates cannot be in the future. Assignment create/update dates cannot be before today. A due date is inclusive through 23:59:59 UTC. A request cannot contain unknown JSON fields. Whitespace-only names and descriptions are rejected.

## Error contract

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Please correct the highlighted input.",
  "errors": { "email": "must be a well-formed email address" }
}
```

| Status | Meaning |
|---|---|
| 400 | Invalid JSON, validation failure or inconsistent academic input |
| 401 | Wrong credentials, missing/expired/invalid/revoked token |
| 403 | Valid authentication without the necessary role or ownership |
| 404 | Missing resource |
| 405 | Unsupported method on a resource |
| 409 | Duplicate, referenced deletion or stale version |
| 429 | Sign-in limiter reached |
| 500 | Unexpected server failure; no stack trace is returned |

## Local demo walkthrough

1. Start the demo as described in the README.
2. POST `/api/auth/login` with `student@campusiq.local` and `CampusDemo!2026`.
3. Copy the returned token into your API client's bearer authorization field.
4. GET `/api/offerings` and `/api/insights`; only that student's enrollments appear.
5. GET `/api/admin/users` with that token; expect 403.
6. Sign in as `faculty@campusiq.local`. GET `/api/offerings/1/enrollments` to obtain enrollment IDs. Create a session with today's date and an unused period. PUT attendance using those IDs.
7. Sign in as the student, submit to an open assignment, then sign in as faculty and grade it using the returned submission `version`.
8. GET the student's academic endpoint and confirm the grade and feedback.
9. Log out, then reuse that token; expect 401.

Use the executable `scripts/smoke.py` for a full real-HTTP acceptance run against a disposable MySQL database. It creates isolated records using a unique suffix and tests both positive and negative cases. Do not point it at real student records.

## Productivity workspace

All `/api/workspace` endpoints require a valid bearer token. Request bodies reject
unknown fields. Date-only values use UTC calendar dates.

| Method | Route | Behavior |
|---|---|---|
| GET | `/api/workspace/tasks` | Current user's tasks, ordered by completion and date; maximum 200 |
| POST | `/api/workspace/tasks` | Create a private task: `title`, `dueDate`, `priority` (`LOW`, `MEDIUM`, `HIGH`), `completed` |
| PUT | `/api/workspace/tasks/{id}` | Update the owner's task with the same fields plus its current `version`; stale writes return 409 |
| DELETE | `/api/workspace/tasks/{id}` | Remove the owner's task; another user's task returns 404, including for administrators |
| GET | `/api/workspace/agenda` | Assignments for visible offerings; students see only their own submission status and score |
| GET | `/api/workspace/announcements` | Latest 100 active campus-wide and permitted class announcements, with personal read status |
| POST | `/api/workspace/announcements` | `title`, `body`, nullable `offeringId`; Admin may publish campus-wide or to any class; Faculty only to owned classes |
| PUT | `/api/workspace/announcements/{id}/read` | Mark a visible announcement read for the current user; sequential repeats are idempotent |
| PUT | `/api/workspace/announcements/{id}/archive` | Author or Admin archives a visible announcement; the underlying record is retained |

Students cannot publish or archive announcements. A reassigned faculty member
must still have class access to archive an old class post. Read receipts never
expose other users' read status. Campus announcements are in-app posts; no email,
push notification, or external messaging delivery is implemented.

## JDBC academic reporting

`GET /api/reports/academic` returns one aggregate row per permitted enrollment.
Admin sees all enrollments, Faculty only their assigned offerings, and Students
only their own enrollments. The authenticated role and user ID supply the SQL
scope; request query parameters cannot select another identity. SQL dates and
user IDs are bound as JDBC parameters. Missing attendance, assessment and
past-due assignment data remain `null`, not fabricated zeros. Child tables are
aggregated before joins to prevent attendance or grades being multiplied.

Learning analytics and CSV export consume this endpoint. The existing
`/api/insights` endpoints continue providing the model and rule-based advice.

## AI learning coach

- `GET /api/ai/coach/{enrollmentId}` returns the current insight, logistic model type, and three one-input comparisons when a baseline exists.
- `POST /api/ai/coach/{enrollmentId}/simulate` accepts `attendancePercent` (0–100), `academicPercent` (0–100), `submissionRate` (0–1), all required. It returns current and hypothetical predictions and `probabilityChangePoints` (scenario minus current, in percentage points). No database writes occur.
- Both endpoints require authentication and the same enrollment ownership checks as insights. A missing baseline or unavailable model yields no numerical difference. Hypothetical predictions may exist with user-supplied inputs even when the recorded baseline is incomplete.
