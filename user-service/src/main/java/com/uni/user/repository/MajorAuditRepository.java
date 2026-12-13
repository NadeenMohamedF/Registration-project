package com.uni.user.repository;

import com.uni.user.model.MajorAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MajorAuditRepository extends JpaRepository<MajorAudit, Long> {
    List<MajorAudit> findByUserIdOrderByChangedAtDesc(Long userId);
}
