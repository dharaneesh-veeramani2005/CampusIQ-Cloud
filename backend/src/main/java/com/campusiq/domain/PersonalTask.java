package com.campusiq.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter @Setter @Entity @Table(name="personal_tasks")
public class PersonalTask extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) private User owner;
    @Column(nullable=false, length=160) private String title;
    @Column(nullable=false) private LocalDate dueDate;
    @Column(nullable=false, length=12) private String priority;
    @Column(nullable=false) private boolean completed;
}
