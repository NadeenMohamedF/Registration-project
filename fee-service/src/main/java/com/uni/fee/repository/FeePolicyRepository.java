package com.uni.fee.repository;

import com.uni.fee.model.FeePolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeePolicyRepository extends JpaRepository<FeePolicy, Long> {
    Optional<FeePolicy> findByStudySystemAndAdmissionYear(String studySystem, int admissionYear);
    List<FeePolicy> findByStudySystem(String studySystem);
}
