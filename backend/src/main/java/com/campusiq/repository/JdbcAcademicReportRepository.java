package com.campusiq.repository;

import com.campusiq.domain.Role;
import com.campusiq.dto.AcademicReportRow;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Direct JDBC reporting; each child table is aggregated before joining to avoid double counting. */
@Repository @RequiredArgsConstructor
public class JdbcAcademicReportRepository {
    private final JdbcTemplate jdbc;
    private static final String REPORT_SQL = """
        SELECT e.id AS enrollment_id, u.name AS student_name, c.name AS course_name,
               COALESCE(att.present_count, 0) AS present_count,
               COALESCE(att.absent_count, 0) AS absent_count,
               COALESCE(att.excused_count, 0) AS excused_count,
               COALESCE(cs.session_count, 0) AS session_count,
               grades.academic_percent,
               COALESCE(due.assignment_count, 0) AS due_count,
               COALESCE(sub.submitted_count, 0) AS submitted_count
        FROM enrollments e
        JOIN students s ON s.id = e.student_id
        JOIN users u ON u.id = s.user_id
        JOIN offerings o ON o.id = e.offering_id
        JOIN courses c ON c.id = o.course_id
        JOIN faculty f ON f.id = o.faculty_id
        LEFT JOIN (
            SELECT enrollment_id,
                SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) AS present_count,
                SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) AS absent_count,
                SUM(CASE WHEN status = 'EXCUSED' THEN 1 ELSE 0 END) AS excused_count
            FROM attendance GROUP BY enrollment_id
        ) att ON att.enrollment_id = e.id
        LEFT JOIN (
            SELECT offering_id, COUNT(*) AS session_count
            FROM class_sessions GROUP BY offering_id
        ) cs ON cs.offering_id = o.id
        LEFT JOIN (
            SELECT enrollment_id, AVG(100.0 * score / max_score) AS academic_percent
            FROM academic_records GROUP BY enrollment_id
        ) grades ON grades.enrollment_id = e.id
        LEFT JOIN (
            SELECT offering_id, COUNT(*) AS assignment_count
            FROM assignments WHERE due_date < ? GROUP BY offering_id
        ) due ON due.offering_id = o.id
        LEFT JOIN (
            SELECT subm.enrollment_id, COUNT(*) AS submitted_count
            FROM submissions subm JOIN assignments a ON a.id = subm.assignment_id
            WHERE a.due_date < ? GROUP BY subm.enrollment_id
        ) sub ON sub.enrollment_id = e.id
        WHERE
        """;

    public List<AcademicReportRow> findVisible(Role role, long userId, LocalDate today) {
        // The role comes from the authenticated principal, never from request parameters.
        String scope = switch (role) {
            case ADMIN -> "1 = 1";
            case FACULTY -> "f.user_id = ?";
            case STUDENT -> "s.user_id = ?";
        };
        var params = new ArrayList<Object>();
        params.add(java.sql.Date.valueOf(today));
        params.add(java.sql.Date.valueOf(today));
        if (role != Role.ADMIN) params.add(userId);
        return jdbc.query(REPORT_SQL + scope + " ORDER BY c.name, u.name, e.id", this::mapRow, params.toArray());
    }

    private AcademicReportRow mapRow(ResultSet rs, int rowNumber) throws SQLException {
        int present=rs.getInt("present_count"), absent=rs.getInt("absent_count"), excused=rs.getInt("excused_count");
        int due=rs.getInt("due_count");
        Double attendance=present+absent==0?null:100.0*present/(present+absent);
        double academicValue=rs.getDouble("academic_percent");
        Double academic=rs.wasNull()?null:academicValue;
        Double submissionRate=due==0?null:(double)rs.getInt("submitted_count")/due;
        String risk=attendance==null?"NO_DATA":attendance<65?"HIGH":attendance<75?"WATCH":"ON_TRACK";
        return new AcademicReportRow(rs.getLong("enrollment_id"),rs.getString("student_name"),rs.getString("course_name"),
            present,absent,excused,Math.max(0,rs.getInt("session_count")-present-absent-excused),
            attendance,academic,submissionRate,risk);
    }
}
