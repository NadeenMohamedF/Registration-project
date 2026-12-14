package com.uni.grade.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "term_publications")
@Getter @Setter
public class TermPublication {
    @Id
    private Long termId;
    private Long publishedBy;
    private LocalDateTime publishedAt;
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean pending;
    private UUID standingBatchId;
    private Integer gradeCount;

    @ElementCollection
    @CollectionTable(name = "term_publication_students", joinColumns = @JoinColumn(name = "term_id"))
    @Column(name = "student_id", nullable = false)
    private Set<Long> studentIds = new HashSet<>();
}
