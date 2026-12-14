package com.uni.branching.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "allocations", uniqueConstraints = @UniqueConstraint(columnNames = {"roundId", "studentId"}))
@Getter @Setter
public class Allocation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long roundId;
    private Long studentId;
    private Long majorId;
    private boolean manual;
}
