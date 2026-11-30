package com.campusiq.dto;

import com.campusiq.domain.*;
import java.time.*;
import java.util.*;

public final class Views {
    private Views() {}
    public record PageView<T>(List<T> content, long totalElements, int totalPages, int number, int size, boolean last) {}
    public record UserView(Long id, String name, String email, Role role, boolean active, long version) {}
    public record ProfileView(Long id, Long userId, String name, String email, Long departmentId,
                              String department, String identifier, boolean active) {}
    public record DepartmentView(Long id, String code, String name) {}
    public record CourseView(Long id, String code, String name, int credits, Long departmentId, String department) {}
    public record OfferingView(Long id, Long courseId, String code, String course, String term, String section,
                               Long facultyId, String faculty) {}
    public record EnrollmentView(Long id, Long studentId, String student, String rollNumber, Long offeringId) {}
    public record SessionView(Long id, Long offeringId, LocalDate sessionDate, int period) {}
    public record AttendanceView(Long enrollmentId, String student, AttendanceStatus status) {}
    public record AssignmentView(Long id, Long offeringId, String title, String description, LocalDate dueDate, int maxScore) {}
    public record SubmissionView(Long id, Long assignmentId, Long enrollmentId, String student, String content,
                                 LocalDateTime submittedAt, Integer score, String feedback, long version) {}
    public record RecordView(Long id, Long enrollmentId, String assessment, int score, int maxScore) {}
    public record AttendanceHistory(Long sessionId, LocalDate date, int period, AttendanceStatus status) {}
    public record AcademicView(EnrollmentView enrollment, OfferingView offering, List<AttendanceHistory> attendance,
                               List<RecordView> records, List<SubmissionView> submissions) {}
    public record Dashboard(String role, long students, long faculty, long courses, long offerings,
                            long assignments, long markedAttendance) {}
    public record Prediction(boolean available, String provenance, Double failureProbability, String message) {}
    public record Insight(Long enrollmentId, String student, String course, int markedSessions, int present,
                          int absent, int excused, int unmarkedSessions, Double attendancePercent,
                          Double academicPercent, Double submissionRate, String attendanceRisk,
                          Prediction prediction, List<String> recommendations) {}
    public static UserView user(User u) { return new UserView(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.isActive(),u.getVersion()); }
    public static DepartmentView department(Department d) { return new DepartmentView(d.getId(),d.getCode(),d.getName()); }
    public static CourseView course(Course c) { return new CourseView(c.getId(),c.getCode(),c.getName(),c.getCredits(),c.getDepartment().getId(),c.getDepartment().getName()); }
    public static OfferingView offering(Offering o) { return new OfferingView(o.getId(),o.getCourse().getId(),o.getCourse().getCode(),o.getCourse().getName(),o.getTerm(),o.getSection(),o.getFaculty().getId(),o.getFaculty().getUser().getName()); }
    public static EnrollmentView enrollment(Enrollment e) { return new EnrollmentView(e.getId(),e.getStudent().getId(),e.getStudent().getUser().getName(),e.getStudent().getRollNumber(),e.getOffering().getId()); }
    public static SessionView session(ClassSession s) { return new SessionView(s.getId(),s.getOffering().getId(),s.getSessionDate(),s.getPeriod()); }
    public static AssignmentView assignment(Assignment a) { return new AssignmentView(a.getId(),a.getOffering().getId(),a.getTitle(),a.getDescription(),a.getDueDate(),a.getMaxScore()); }
    public static SubmissionView submission(Submission s) { return new SubmissionView(s.getId(),s.getAssignment().getId(),s.getEnrollment().getId(),s.getEnrollment().getStudent().getUser().getName(),s.getContent(),s.getSubmittedAt(),s.getScore(),s.getFeedback(),s.getVersion()); }
    public static RecordView record(AcademicRecord a) { return new RecordView(a.getId(),a.getEnrollment().getId(),a.getAssessment(),a.getScore(),a.getMaxScore()); }
}
