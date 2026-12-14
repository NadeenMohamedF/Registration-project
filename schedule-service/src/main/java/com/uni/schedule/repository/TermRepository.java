package com.uni.schedule.repository;

import com.uni.schedule.model.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.*;

public interface TermRepository extends JpaRepository<Term, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Term> findLockedById(Long id);

    boolean existsByName(String name);
    List<Term> findByStatusIn(Collection<TermStatus> statuses);
}
