package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="class_sessions", uniqueConstraints=@UniqueConstraint(columnNames={"offering_id", "session_date", "period"}))
public class ClassSession extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Offering offering;
    @Column(nullable=false)
    private LocalDate sessionDate;
    @Column(nullable=false)
    private int period;
}
