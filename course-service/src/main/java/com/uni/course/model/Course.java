package com.uni.course.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "courses")
@org.hibernate.annotations.Check(constraints = "credits >= 0 AND credits <= 6")
@Getter @Setter
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private int credits;
    @Column(nullable = false)
    private boolean active = true;
}
