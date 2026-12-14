package com.uni.branching.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "preferences", uniqueConstraints = @UniqueConstraint(columnNames = {"roundId", "studentId"}))
@Getter @Setter
public class Preference {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long roundId;
    private Long studentId;
    private String studentName;
    private double gpa;
    private int earnedHours;
    private LocalDateTime submittedAt = LocalDateTime.now();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "preference_majors", joinColumns = @JoinColumn(name = "preference_id"))
    @OrderColumn(name = "rank_pos")
    @Column(name = "major_id")
    private List<Long> rankedMajorIds = new ArrayList<>();
}
