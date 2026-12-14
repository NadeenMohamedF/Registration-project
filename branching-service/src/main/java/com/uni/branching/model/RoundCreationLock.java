package com.uni.branching.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "round_creation_lock")
public class RoundCreationLock {
    @Id
    private Integer id;
}
