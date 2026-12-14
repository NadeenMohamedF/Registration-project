package com.uni.schedule.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "exams", uniqueConstraints = @UniqueConstraint(columnNames = {"termId", "courseId"}))
@Getter @Setter
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long termId;
    private Long courseId;
    private String courseCode;
    private LocalDate examDate;
    private LocalTime startTime;
    private LocalTime endTime;
}
