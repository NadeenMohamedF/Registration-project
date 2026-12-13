package com.uni.course.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "prerequisites", uniqueConstraints = @UniqueConstraint(columnNames = {"courseId", "prerequisiteId"}))
@Getter @Setter
public class Prerequisite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long courseId;
    private Long prerequisiteId;
}
