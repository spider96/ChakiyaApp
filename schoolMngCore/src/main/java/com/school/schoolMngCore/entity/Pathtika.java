package com.school.schoolMngCore.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "pathtika")
@Getter
@Setter
public class Pathtika {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User teacher;

    @ManyToOne
    private SchoolClass schoolClass;

    private String subject;
    private String topic;

    private LocalDate taughtDate;
}
