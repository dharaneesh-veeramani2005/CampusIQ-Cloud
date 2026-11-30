package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="submissions", uniqueConstraints=@UniqueConstraint(columnNames={"assignment_id", "enrollment_id"}))
public class Submission extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Assignment assignment;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Enrollment enrollment;
    @Column(nullable=false, length=10000)
    private String content;
    @Column(nullable=false)
    private LocalDateTime submittedAt;

    private Integer score;
    @Column(length=2000)
    private String feedback;
}
