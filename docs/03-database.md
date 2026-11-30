# Database schema and relationships

The authoritative executable SQL is `backend/src/main/resources/db/migration/V1__academic_schema.sql`. Flyway applies it on first startup; Hibernate validates rather than creating or silently changing tables. Never edit an applied migration. Add a `V2__...sql` migration for subsequent schema changes.

## Academic structure

```mermaid
erDiagram
    USERS ||--o| STUDENTS : "student profile"
    USERS ||--o| FACULTY : "faculty profile"
    DEPARTMENTS ||--o{ STUDENTS : has
    DEPARTMENTS ||--o{ FACULTY : has
    DEPARTMENTS ||--o{ COURSES : offers
    COURSES ||--o{ OFFERINGS : "runs each term"
    FACULTY ||--o{ OFFERINGS : teaches
    OFFERINGS ||--o{ ENROLLMENTS : contains
    STUDENTS ||--o{ ENROLLMENTS : joins
```

## Activity structure

```mermaid
erDiagram
    OFFERINGS ||--o{ CLASS_SESSIONS : schedules
    CLASS_SESSIONS ||--o{ ATTENDANCE : records
    ENROLLMENTS ||--o{ ATTENDANCE : receives
    OFFERINGS ||--o{ ASSIGNMENTS : assigns
    ASSIGNMENTS ||--o{ SUBMISSIONS : receives
    ENROLLMENTS ||--o{ SUBMISSIONS : submits
    ENROLLMENTS ||--o{ ACADEMIC_RECORDS : earns
```

| Table | Main fields and constraints |
|---|---|
| `users` | Name, unique normalized email, password hash, role, active, token version |
| `students` | Unique user FK, department FK, unique roll number |
| `faculty` | Unique user FK, department FK, unique employee number |
| `departments` | Unique code, name |
| `courses` | Unique code, name, department FK, credits 1–10 |
| `offerings` | Course FK, faculty FK, term, section; unique course/term/section |
| `enrollments` | Offering FK, student FK; unique offering/student |
| `class_sessions` | Offering FK, date, period 1–12; unique offering/date/period |
| `attendance` | Session FK, enrollment FK, PRESENT/ABSENT/EXCUSED; unique pair |
| `assignments` | Offering FK, title, instructions, due date, max score 1–1000 |
| `submissions` | Assignment FK, enrollment FK, content, UTC submitted time, optional score and feedback; unique pair |
| `academic_records` | Enrollment FK, assessment name, score and maximum; unique enrollment/assessment |

Every entity also has an identity primary key, creation time and optimistic-lock version. MySQL indexes unique keys and foreign-key columns; additional indexes should be chosen from real query plans. `utf8mb4` supports international names. Java normalizes email to lowercase; MySQL's configured case-insensitive collation also rejects case-only duplicates. H2's collation behavior is not identical, which is why an actual MySQL acceptance test is included.

The design avoids putting a student's name or a course title on every attendance row. Profiles reference identity, offerings reference catalog courses, and activity references enrollments. This keeps non-key facts with their owning entity and avoids common insertion/update anomalies.

Cross-table constraints that depend on multiple rows are enforced in the service: an attendance session and enrollment must refer to the same offering; a submission must belong to the authenticated student's enrollment; a grade cannot exceed that assignment's current maximum. Direct SQL writes can bypass these business rules and are not a supported application workflow.

## Calculation definitions

* Attendance percentage = `100 × PRESENT / (PRESENT + ABSENT)`. EXCUSED and unmarked sessions are excluded. A zero denominator returns no data, not zero attendance.
* Unmarked count = recorded class-session count minus this enrollment's attendance-row count. Sessions created before enrollment are currently included in this unmarked display; they do not affect the percentage. Enrollment-effective dates are a future enhancement.
* Academic percentage = mean of each recorded assessment's percentage; assessments have equal weight. Assignment grades are shown separately and are not silently mixed into the exam average.
* Submission rate = submitted past-due assignments / all past-due assignments for that offering. Future assignments do not penalize the student. No past-due assignment means no feature value.
* Risk thresholds: below 65% is HIGH, 65–<75% WATCH, ≥75% ON_TRACK. These are project planning defaults, not a claim about institutional regulations.
* Assignment deadlines are the end of the due date in UTC. The UI states this explicitly. The current implementation rejects late submissions.

## Useful SQL for interviews and verification

```sql
-- Attendance percentage with a denominator that excludes excused entries.
SELECT e.id AS enrollment_id, u.name,
       ROUND(100.0 * SUM(CASE WHEN a.status = 'PRESENT' THEN 1 ELSE 0 END)
          / NULLIF(SUM(CASE WHEN a.status IN ('PRESENT','ABSENT') THEN 1 ELSE 0 END),0),2)
          AS attendance_percent
FROM enrollments e
JOIN students s ON s.id = e.student_id
JOIN users u ON u.id = s.user_id
LEFT JOIN attendance a ON a.enrollment_id = e.id
GROUP BY e.id, u.name;

-- Per-student assessment average within one enrollment.
SELECT enrollment_id, AVG(100.0 * score / max_score) AS academic_percent
FROM academic_records
GROUP BY enrollment_id;

-- Identify students without any submissions to a particular assignment.
SELECT s.roll_number, u.name
FROM assignments a
JOIN enrollments e ON e.offering_id = a.offering_id
JOIN students s ON s.id = e.student_id
JOIN users u ON u.id = s.user_id
LEFT JOIN submissions sub ON sub.assignment_id = a.id AND sub.enrollment_id = e.id
WHERE a.id = 1 AND sub.id IS NULL;
```

Use a restricted application account and a separate migration account in production; see `deploy/provision-db.sql`. Backup and restore procedures are in the deployment guide.
