package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="faculty")
public class Faculty extends BaseEntity {
    @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", unique=true)
    private User user;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Department department;
    @Column(nullable=false, unique=true, length=30)
    private String employeeNumber;
}
