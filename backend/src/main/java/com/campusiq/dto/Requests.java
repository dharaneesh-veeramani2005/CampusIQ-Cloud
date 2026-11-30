package com.campusiq.dto;

import com.campusiq.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class Requests {
    private Requests() {}
    public record Login(@NotBlank @Email @Size(max=190) String email, @NotBlank @Size(max=72) String password) {}
    public record Password(@NotBlank @Size(max=72) String currentPassword,
                           @NotBlank @Size(min=12,max=72) String newPassword) {}
    public record UserCreate(@NotBlank @Size(max=100) String name, @NotBlank @Email @Size(max=190) String email,
        @NotBlank @Size(min=12,max=72) String password, @NotNull Role role,
        @NotNull @Positive Long departmentId, @NotBlank @Size(max=30) String identifier) {}
    public record UserUpdate(@NotBlank @Size(max=100) String name, @NotNull Boolean active, @Min(0) long version) {}
    public record DepartmentWrite(@NotBlank @Pattern(regexp="[A-Z0-9_-]{2,20}") String code,
                                  @NotBlank @Size(max=100) String name) {}
    public record CourseWrite(@NotBlank @Pattern(regexp="[A-Z0-9_-]{2,20}") String code,
        @NotBlank @Size(max=100) String name, @Min(1) @Max(10) int credits, @NotNull @Positive Long departmentId) {}
    public record OfferingWrite(@NotNull @Positive Long courseId, @NotNull @Positive Long facultyId,
        @NotBlank @Size(max=30) String term, @NotBlank @Size(max=20) String section) {}
    public record EnrollmentWrite(@NotNull @Positive Long studentId) {}
    public record SessionWrite(@NotNull @PastOrPresent LocalDate sessionDate, @Min(1) @Max(12) int period) {}
    public record AttendanceMark(@NotNull @Positive Long enrollmentId, @NotNull AttendanceStatus status) {}
    public record AttendanceWrite(@NotEmpty @Size(max=500) List<@Valid AttendanceMark> marks) {}
    public record AssignmentWrite(@NotBlank @Size(max=150) String title, @NotBlank @Size(max=5000) String description,
        @NotNull @FutureOrPresent LocalDate dueDate, @Min(1) @Max(1000) int maxScore) {}
    public record SubmissionWrite(@NotBlank @Size(max=10000) String content) {}
    public record Grade(@Min(0) int score, @NotNull @Size(max=2000) String feedback, @Min(0) long version) {}
    public record RecordWrite(@NotBlank @Size(max=100) String assessment, @Min(0) int score,
                              @Min(1) @Max(1000) int maxScore) {}
}
