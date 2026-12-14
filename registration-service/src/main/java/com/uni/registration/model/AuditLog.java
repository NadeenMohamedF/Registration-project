package com.uni.registration.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Getter @Setter
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String action;
    private Long studentId;
    private Long actorId;
    private Long sectionId;
    private Long termId;
    @Column(length = 500)
    private String details;
    private LocalDateTime at = LocalDateTime.now();
}
