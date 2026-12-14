package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamHallRepository extends JpaRepository<ExamHall, Long> {
    boolean existsByName(String name);
}
