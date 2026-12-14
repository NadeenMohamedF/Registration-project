package com.uni.fee.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;


@Entity
@Table(name = "fee_policies", uniqueConstraints = @UniqueConstraint(columnNames = {"studySystem", "admissionYear"}))
@Getter @Setter
public class FeePolicy {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String studySystem;           // MAINSTREAM | CREDIT
    @Column(nullable = false)
    private int admissionYear;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitRate;          // per course or per hour
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal studyExpenses;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal bookFee;

    public String unitType() { return "MAINSTREAM".equals(studySystem) ? "PER_COURSE" : "PER_HOUR"; }
}
