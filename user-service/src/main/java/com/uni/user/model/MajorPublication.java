package com.uni.user.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "major_publications")
public class MajorPublication {
    @Id
    private Long roundId;

    protected MajorPublication() {}

    public MajorPublication(Long roundId) {
        this.roundId = roundId;
    }
}
