package com.campushub.identity.repo;

import com.campushub.identity.domain.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    /** 该学生本学期的全部选课（驱动教学栏子栏分组） */
    List<Enrollment> findByStudentIdAndTerm(Long studentId, String term);

    /** 选了某老师某课的学生（教学内容受众匹配） */
    List<Enrollment> findByTeacherIdAndSubjectAndTerm(Long teacherId, String subject, String term);
}
