package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="courses")
public class Course extends BaseEntity {
    @Column(nullable=false, unique=true, length=20)
    private String code;
    @Column(nullable=false, length=100)
    private String name;
    @Column(nullable=false)
    private int credits;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Department department;
}
