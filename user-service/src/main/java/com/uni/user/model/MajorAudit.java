package com.uni.user.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "major_audit")
@Getter @Setter
public class MajorAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long oldMajorId;
    private Long newMajorId;
    private Long changedBy;
    private LocalDateTime changedAt = LocalDateTime.now();
}
