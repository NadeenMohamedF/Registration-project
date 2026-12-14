package com.uni.registration.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Seat counter of a section. The row is locked with a pessimistic write lock while a student is
 * enrolled/dropped, so two students can never take the last seat at the same time.
 */
@Entity
@Table(name = "section_seats")
@Getter @Setter
public class SectionSeat {
    @Id
    private Long sectionId;
    private int capacity;
    private int enrolledCount;
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean retired;
}
