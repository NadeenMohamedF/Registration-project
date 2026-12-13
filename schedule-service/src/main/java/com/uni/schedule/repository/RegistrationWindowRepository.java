package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RegistrationWindowRepository extends JpaRepository<RegistrationWindow, Long> {
    List<RegistrationWindow> findByTermIdOrderByLevelAsc(Long termId);
    boolean existsByTermIdAndLevel(Long termId, int level);
}
