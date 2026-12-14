package com.uni.course.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "curriculum_items", uniqueConstraints = @UniqueConstraint(columnNames = {"courseId", "majorId"}))
@Getter @Setter
public class CurriculumItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long courseId;
    @Column(nullable = false)
    private int level;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;
    @Column(nullable = false)
    private boolean compulsory;
    private Long majorId;
}
