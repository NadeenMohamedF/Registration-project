package com.uni.fee.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices", uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "termId"}))
@Getter @Setter
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long studentId;
    @Column(nullable = false)
    private Long termId;
    private String studySystem;
    private int admissionYear;
    @Column(precision = 12, scale = 2)
    private BigDecimal tuition = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal studyExpenses = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal bookFee = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal paid = BigDecimal.ZERO;
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_id")
    private List<InvoiceLine> lines = new ArrayList<>();

    public BigDecimal outstanding() { return total.subtract(paid); }

    public boolean isSettled() {
        return !lines.isEmpty() && outstanding().signum() <= 0;
    }

    public String status() {
        if (lines.isEmpty() && total.signum() == 0) return "EMPTY";
        if (isSettled()) return "PAID";
        if (paid.signum() == 0) return "UNPAID";
        return outstanding().signum() > 0 ? "PARTIAL" : "PAID";
    }
}
