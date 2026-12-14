package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.*;

public interface SectionRepository extends JpaRepository<Section, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Section> findLockedById(Long id);

    List<Section> findByTermId(Long termId);
    List<Section> findByTermIdAndCourseId(Long termId, Long courseId);
}
