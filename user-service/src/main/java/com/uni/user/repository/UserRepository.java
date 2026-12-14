package com.uni.user.repository;

import com.uni.user.model.Role;
import com.uni.user.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findLockedById(Long id);

    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByIdAndActiveTrueAndSessionVersion(Long id, long sessionVersion);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByStudentCode(String studentCode);
    List<User> findByRole(Role role);
}
