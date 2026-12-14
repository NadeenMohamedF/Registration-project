package com.uni.grade.repository;

import com.uni.grade.model.TermPublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TermPublicationRepository extends JpaRepository<TermPublication, Long> {
    boolean existsByPendingTrue();
    boolean existsByTermIdAndPendingFalse(Long termId);
    List<TermPublication> findAllByPendingFalse();
}
