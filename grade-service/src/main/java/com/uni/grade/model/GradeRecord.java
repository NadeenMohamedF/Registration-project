package com.uni.grade.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "grade_records", uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "courseId", "termId"}))
@Getter @Setter
public class GradeRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long studentId;
    @Column(nullable = false)
    private Long courseId;
    private String courseCode;
    @Column(nullable = false)
    private Long termId;
    private int credits;
    @Column(nullable = false)
    private int score;                    // 0-100
    @Column(nullable = false)
    private String letter;
    @Column(nullable = false)
    private double points;
    private boolean passed;
    @Column(nullable = false)
    private int attemptNo = 1;
    private Long enteredBy;
    private LocalDateTime updatedAt = LocalDateTime.now();
}
