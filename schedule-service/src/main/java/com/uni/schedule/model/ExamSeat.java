package com.uni.schedule.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


@Entity
@Table(name = "exam_seats")
@Getter @Setter
public class ExamSeat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long examId;
    private Long studentId;
    private Long hallId;
    private String hallName;
    private Integer seatNo;
    @Column(nullable = false)
    private String status;
}
