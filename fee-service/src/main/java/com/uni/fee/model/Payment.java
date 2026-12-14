package com.uni.fee.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter @Setter
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    @Column(precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(length = 1000)
    private String allocation;            // e.g. "invoice 3: 500.00; credit: 20.00"
    private LocalDateTime paidAt = LocalDateTime.now();
}
