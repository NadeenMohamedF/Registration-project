package com.uni.schedule.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;


@Entity
@Table(name = "registration_windows", uniqueConstraints = @UniqueConstraint(columnNames = {"termId", "level"}))
@Getter @Setter
public class RegistrationWindow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long termId;
    @Column(name = "level")
    private int level;
    private LocalDateTime opensAt;
    private LocalDateTime closesAt;
}
