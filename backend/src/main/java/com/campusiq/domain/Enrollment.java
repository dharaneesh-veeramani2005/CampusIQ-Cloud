package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="enrollments", uniqueConstraints=@UniqueConstraint(columnNames={"offering_id", "student_id"}))
public class Enrollment extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Offering offering;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Student student;
}
