package com.campusiq.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public final class WorkspaceDtos {
    private WorkspaceDtos() {}
    public record TaskWrite(@NotBlank @Size(max=160) String title, @NotNull LocalDate dueDate,
        @NotBlank @Pattern(regexp="LOW|MEDIUM|HIGH") String priority, boolean completed, @Min(0) Long version) {}
    public record TaskView(long id, String title, LocalDate dueDate, String priority, boolean completed, long version) {}
    public record AgendaView(long id, long offeringId, String title, String course, LocalDate dueDate, String status, Integer score, int maxScore) {}
    public record AnnouncementWrite(@NotBlank @Size(max=160) String title, @NotBlank @Size(max=4000) String body, @Positive Long offeringId) {}
    public record AnnouncementView(long id, String title, String body, String author, String audience, Long offeringId,
        LocalDateTime createdAt, boolean read, boolean canArchive) {}
}
