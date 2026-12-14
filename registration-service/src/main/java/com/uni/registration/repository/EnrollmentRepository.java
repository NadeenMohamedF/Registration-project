package com.uni.registration.repository;

import com.uni.registration.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsBySectionIdAndStatusIn(Long sectionId, Collection<EnrollmentStatus> statuses);
    List<Enrollment> findByStudentIdAndTermIdAndStatusIn(Long studentId, Long termId, Collection<EnrollmentStatus> statuses);
    List<Enrollment> findBySectionIdAndStatusOrderByIdAsc(Long sectionId, EnrollmentStatus status);
    List<Enrollment> findByTermIdAndCourseIdAndStatus(Long termId, Long courseId, EnrollmentStatus status);
    List<Enrollment> findByTermIdAndStatus(Long termId, EnrollmentStatus status);
    List<Enrollment> findByStudentIdOrderByIdDesc(Long studentId);
}
