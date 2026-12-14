package com.uni.branching.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "round_majors")
@Getter @Setter
public class RoundMajor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long majorId;
    private String majorName;
    private double minGpa;
    private Integer capacity;
}
