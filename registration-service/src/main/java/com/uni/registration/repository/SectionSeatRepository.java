package com.uni.registration.repository;

import com.uni.registration.model.SectionSeat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SectionSeatRepository extends JpaRepository<SectionSeat, Long> {
    @Modifying
    @Query(value = "insert into section_seats (section_id, capacity, enrolled_count, retired) " +
            "values (:id, :capacity, 0, false) on conflict do nothing", nativeQuery = true)
    void ensure(@Param("id") Long id, @Param("capacity") int capacity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SectionSeat s where s.sectionId = :id")
    Optional<SectionSeat> lockById(@Param("id") Long id);
}
