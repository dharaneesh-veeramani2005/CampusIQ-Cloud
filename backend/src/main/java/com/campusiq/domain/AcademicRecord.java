package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="academic_records", uniqueConstraints=@UniqueConstraint(columnNames={"enrollment_id", "assessment"}))
public class AcademicRecord extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Enrollment enrollment;
    @Column(nullable=false, length=100)
    private String assessment;
    @Column(nullable=false)
    private int score;
    @Column(nullable=false)
    private int maxScore;
}
