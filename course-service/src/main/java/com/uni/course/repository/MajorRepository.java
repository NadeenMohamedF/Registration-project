package com.uni.course.repository;

import com.uni.course.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface MajorRepository extends JpaRepository<Major, Long> {
    boolean existsByCode(String code);
    List<Major> findByActiveTrue();
}
