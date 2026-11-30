package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="assignments")
public class Assignment extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Offering offering;
    @Column(nullable=false, length=150)
    private String title;
    @Column(nullable=false, length=5000)
    private String description;
    @Column(nullable=false)
    private LocalDate dueDate;
    @Column(nullable=false)
    private int maxScore;
}
