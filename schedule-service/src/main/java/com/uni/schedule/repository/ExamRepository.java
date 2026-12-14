package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByTermId(Long termId);
    boolean existsByTermIdAndCourseId(Long termId, Long courseId);
    List<Exam> findByExamDate(java.time.LocalDate date);
}
