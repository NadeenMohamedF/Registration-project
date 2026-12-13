package com.uni.course.repository;

import com.uni.course.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CurriculumItemRepository extends JpaRepository<CurriculumItem, Long> {
    List<CurriculumItem> findByMajorIdIsNull();
    List<CurriculumItem> findByMajorId(Long majorId);
    List<CurriculumItem> findByCourseId(Long courseId);
}
