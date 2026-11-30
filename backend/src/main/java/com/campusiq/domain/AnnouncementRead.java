package com.campusiq.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Entity @Table(name="announcement_reads", uniqueConstraints=@UniqueConstraint(columnNames={"announcement_id","reader_id"}))
public class AnnouncementRead extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) private Announcement announcement;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) private User reader;
}
