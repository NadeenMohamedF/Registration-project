package com.uni.fee.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "invoice_lines")
@Getter @Setter
public class InvoiceLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long courseId;
    private String courseCode;
    private int units;                    // 1 for PER_COURSE, credit hours for PER_HOUR
    @Column(precision = 12, scale = 2)
    private BigDecimal unitRate;
    @Column(precision = 12, scale = 2)
    private BigDecimal amount;
}
