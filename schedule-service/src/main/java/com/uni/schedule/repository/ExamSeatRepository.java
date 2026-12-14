package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ExamSeatRepository extends JpaRepository<ExamSeat, Long> {
    List<ExamSeat> findByExamId(Long examId);
    List<ExamSeat> findByStudentId(Long studentId);
    void deleteByExamId(Long examId);
}
