package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="attendance", uniqueConstraints=@UniqueConstraint(columnNames={"session_id", "enrollment_id"}))
public class Attendance extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private ClassSession session;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Enrollment enrollment;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private AttendanceStatus status;
}
