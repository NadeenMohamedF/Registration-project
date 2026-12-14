package com.uni.branching.repository;

import com.uni.branching.model.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.*;

public interface RoundRepository extends JpaRepository<Round, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Round> findLockedById(Long id);

    Optional<Round> findFirstByStatus(RoundStatus status);
}
