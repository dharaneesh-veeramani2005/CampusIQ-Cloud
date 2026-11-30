package com.campusiq.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Entity @Table(name="announcements")
public class Announcement extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) private User author;
    @ManyToOne(fetch=FetchType.LAZY) private Offering offering;
    @Column(nullable=false, length=160) private String title;
    @Column(nullable=false, length=4000) private String body;
    @Column(nullable=false) private boolean archived;
}
