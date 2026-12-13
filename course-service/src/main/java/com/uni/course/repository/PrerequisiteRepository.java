package com.uni.course.repository;

import com.uni.course.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PrerequisiteRepository extends JpaRepository<Prerequisite, Long> {
    List<Prerequisite> findByCourseId(Long courseId);
    List<Prerequisite> findByPrerequisiteId(Long prerequisiteId);
    void deleteByCourseId(Long courseId);
}
