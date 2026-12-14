package com.uni.branching.repository;

import com.uni.branching.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {
    List<Allocation> findByRoundId(Long roundId);
    Optional<Allocation> findByRoundIdAndStudentId(Long roundId, Long studentId);
}
