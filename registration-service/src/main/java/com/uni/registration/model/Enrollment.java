package com.uni.registration.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "enrollments", indexes = {
        @Index(columnList = "studentId,termId"), @Index(columnList = "sectionId,status")})
@Getter @Setter
public class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long studentId;
    @Column(nullable = false)
    private Long sectionId;
    @Column(nullable = false)
    private Long termId;
    @Column(nullable = false)
    private Long courseId;
    private String courseCode;
    private int credits;
    private String studySystem;
    private Integer admissionYear;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime droppedAt;
}
