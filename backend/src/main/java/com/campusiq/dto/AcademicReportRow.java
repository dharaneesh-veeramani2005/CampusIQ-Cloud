package com.campusiq.dto;

public record AcademicReportRow(long enrollmentId, String student, String course,
    int present, int absent, int excused, int unmarkedSessions,
    Double attendancePercent, Double academicPercent, Double submissionRate,
    String attendanceRisk) {}
