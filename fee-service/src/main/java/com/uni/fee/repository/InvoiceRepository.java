package com.uni.fee.repository;

import com.uni.fee.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByStudentIdAndTermId(Long studentId, Long termId);
    List<Invoice> findByStudentIdOrderByIdAsc(Long studentId);
    List<Invoice> findByTermIdAndStudentIdIn(Long termId, java.util.Collection<Long> studentIds);
}
