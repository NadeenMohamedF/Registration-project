package com.uni.registration.repository;

import com.uni.registration.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByStudentIdOrderByIdDesc(Long studentId);
    List<AuditLog> findTop200ByOrderByIdDesc();
}
