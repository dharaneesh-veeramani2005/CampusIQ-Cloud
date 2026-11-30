package com.campusiq.domain;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Getter @Setter @Entity @Table(name="users")
public class User extends BaseEntity {
    @Column(nullable=false, length=100)
    private String name;
    @Column(nullable=false, unique=true, length=190)
    private String email;
    @Column(nullable=false, length=100)
    private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20)
    private Role role;
    @Column(nullable=false)
    private boolean active;
    @Column(nullable=false)
    private long tokenVersion;
}
