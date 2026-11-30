# CampusIQ workspace upgrade

## What changed

- A redesigned dashboard prioritizes personal tasks, current course information,
  upcoming assignments and campus announcements.
- Every role has a private planner: create, edit, prioritize, complete, reopen
  and delete tasks. Task updates use optimistic locking.
- The calendar combines personal tasks and visible assignments. Students see
  their own `OPEN`, `MISSING`, `SUBMITTED` or `GRADED` state; staff see open/closed
  deadlines. Dates use UTC, consistent with existing assignment rules.
- Administrators publish campus-wide or course notices. Faculty publish only
  for their assigned classes. Each user has independent server-stored read
  receipts. Authors and administrators can archive permitted posts.
- Learning analytics uses the direct JDBC report endpoint and shows recorded attendance and assessment averages, an
  attendance-support filter, and CSV export of the filtered permitted records.
  CSV cells that could be interpreted as formulas are prefixed with an apostrophe.
- Ctrl/Cmd+K opens keyboard-accessible search across permitted pages and course
  names/codes. The header also provides a search button.
- Light/dark mode follows the system preference initially and remembers an
  explicit choice in local storage. Academic data and tokens are not stored there.

## Data and migration

`V2__workspace_productivity.sql` adds `personal_tasks`, `announcements` and
`announcement_reads`, with owner/scope indexes, unique read receipts and foreign
keys. V1 is unchanged. Flyway applies V2 to existing installations without
replacing academic data.

The demo profile seeds two private tasks for each principal demo role and two
sample announcements. Demo data is in memory and resets on restart. A normal
MySQL deployment persists the same features in its configured database.

The planner supports 200 tasks per account, including completed tasks; users can
remove completed tasks when needed. The announcements feed shows the latest 100
visible active posts. The agenda and analytics retain the application's existing
course/enrollment scale limits; this upgrade does not claim large-campus load
validation.

## Implementation

`WorkspaceService` checks task ownership and announcement audience permissions
before mutations. `WorkspaceController` returns DTOs rather than JPA entities.
The agenda resolves students' submission status from their own enrollment.
The frontend uses the existing same-origin bearer-token API and CSP; user text
is escaped before rendering.

`workspace.js` contains the new views and interactions. The existing academic
screens remain available. The interface uses responsive CSS, native modal
focus handling, labeled controls, reduced-motion support and text alongside
status colors. These are implemented accessibility improvements, not a claim
of a complete WCAG certification.

## Current-platform references

The chosen dashboard features were informed by official Canvas documentation:

- [Customizable dashboards](https://community.instructure.com/en/instructure/kb/articles/664424-how-do-i-customize-my-dashboard-as-a-student)
- [Course to-do lists and deadlines](https://community.instructure.com/en/instructure/kb/articles/662818-how-do-i-use-the-to-do-list-and-sidebar-in-the-dashboard-as-a-student)

The existing performance-risk model remains explicitly labeled as synthetic
in demo mode. This upgrade adds no external LLM, chatbot, or real-data accuracy
claim. Its calendar is in-app; it does not create external calendar events.
