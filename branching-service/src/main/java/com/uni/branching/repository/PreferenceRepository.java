package com.uni.branching.repository;

import com.uni.branching.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PreferenceRepository extends JpaRepository<Preference, Long> {
    List<Preference> findByRoundId(Long roundId);
    Optional<Preference> findByRoundIdAndStudentId(Long roundId, Long studentId);
}
