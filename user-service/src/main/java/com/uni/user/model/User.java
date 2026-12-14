package com.uni.user.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter @Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private long sessionVersion;

    @Column(unique = true)
    private String studentCode;
    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    private StudySystem studySystem;

    private Integer admissionYear;
    private Long majorId;

    private String phone;
    private String address;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private int level = 1;
    @Column(nullable = false)
    private double gpa = 0.0;
    @Column(nullable = false)
    private int earnedHours = 0;
    @Column(nullable = false)
    private boolean academicWarning = false;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
