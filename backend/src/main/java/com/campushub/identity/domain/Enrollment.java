package com.campushub.identity.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 选课关系：教学内容的一等受众维度。
 * 既驱动可见性（受众匹配），也驱动接收端教学栏的"科目+老师"子栏分组。
 */
@Entity
@Table(name = "enrollment")
@Getter
@Setter
@NoArgsConstructor
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    @Column(nullable = false)
    private String subject;

    @Column(name = "class_id")
    private Long classId;

    /** 学期，如 2026S */
    @Column(nullable = false)
    private String term;
}
