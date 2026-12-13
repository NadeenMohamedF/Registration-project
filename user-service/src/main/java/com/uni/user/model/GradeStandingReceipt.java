package com.uni.user.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "grade_standing_receipts")
public class GradeStandingReceipt {
    @Id
    private UUID id;
}
