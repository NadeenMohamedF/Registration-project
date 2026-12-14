package com.uni.registration.service;

import com.uni.registration.model.SectionSeat;
import com.uni.registration.repository.SectionSeatRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SeatProvisioner {
    private final SectionSeatRepository seats;
    private final JdbcTemplate jdbc;

    public SeatProvisioner(SectionSeatRepository seats, JdbcTemplate jdbc) {
        this.seats = seats;
        this.jdbc = jdbc;
    }

    public SectionSeat lockSection(Long sectionId, int capacity) {
        seats.ensure(sectionId, capacity);
        return seats.lockById(sectionId).orElseThrow();
    }

    public void lockStudent(Long studentId) {
        jdbc.update("insert into student_registration_locks (student_id) values (?) on conflict do nothing", studentId);
        jdbc.queryForObject("select student_id from student_registration_locks where student_id = ? for update",
                Long.class, studentId);
    }
}
