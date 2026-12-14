package com.uni.schedule.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;


@Entity
@Table(name = "sections", uniqueConstraints = @UniqueConstraint(columnNames = {"termId", "courseId", "groupNumber"}))
@Getter @Setter
public class Section {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long termId;
    @Column(nullable = false)
    private Long courseId;
    private String courseCode;
    private String courseName;
    private int credits;
    @Column(nullable = false)
    private int groupNumber;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DayOfWeek dayOfWeek;
    @Column(nullable = false)
    private LocalTime startTime;
    @Column(nullable = false)
    private LocalTime endTime;
    @Column(nullable = false)
    private String hall;
    @Column(nullable = false)
    private String instructor;
    @Column(nullable = false)
    private int capacity;
}
