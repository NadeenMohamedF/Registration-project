package com.uni.fee.repository;

import com.uni.fee.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByStudentIdOrderByIdDesc(Long studentId);
}
