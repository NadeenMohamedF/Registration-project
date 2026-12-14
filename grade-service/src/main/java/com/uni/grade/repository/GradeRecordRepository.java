package com.uni.grade.repository;

import com.uni.grade.model.GradeRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface GradeRecordRepository extends JpaRepository<GradeRecord, Long> {
    List<GradeRecord> findByStudentId(Long studentId);
    List<GradeRecord> findByTermId(Long termId);
    List<GradeRecord> findByStudentIdAndCourseId(Long studentId, Long courseId);
    Optional<GradeRecord> findByStudentIdAndCourseIdAndTermId(Long studentId, Long courseId, Long termId);
}
