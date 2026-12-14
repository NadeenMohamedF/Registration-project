package com.uni.course.repository;

import com.uni.course.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface StudySystemRepository extends JpaRepository<StudySystem, Long> {
    Optional<StudySystem> findByCode(String code);
}
