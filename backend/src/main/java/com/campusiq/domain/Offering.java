package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="offerings", uniqueConstraints=@UniqueConstraint(columnNames={"course_id", "term", "section"}))
public class Offering extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Course course;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Faculty faculty;
    @Column(nullable=false, length=30)
    private String term;
    @Column(nullable=false, length=20)
    private String section;
}
