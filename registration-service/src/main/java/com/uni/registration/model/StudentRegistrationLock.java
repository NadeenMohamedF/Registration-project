package com.uni.registration.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_registration_locks")
public class StudentRegistrationLock {
    @Id
    private Long studentId;
}
