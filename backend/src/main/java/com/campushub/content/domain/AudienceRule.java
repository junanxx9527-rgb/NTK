package com.campushub.content.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

/**
 * 受众规则：三维可组合（组织 / 身份标签 / 选课关系）。
 * 一条内容的多条规则之间 OR；单条规则内各维度 AND。
 */
@Entity
@Table(name = "audience_rule")
@Getter
@Setter
@NoArgsConstructor
public class AudienceRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    /** 维度① 组织范围（含子树） */
    @Column(name = "org_id")
    private Long orgId;

    /** 维度② 身份/角色标签，须全部命中 */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "require_tags", columnDefinition = "text[]", nullable = false)
    private List<String> requireTags = List.of();

    /** 维度③ 选课关系 */
    @Column(name = "course_teacher_id")
    private Long courseTeacherId;

    @Column(name = "course_subject")
    private String courseSubject;

    @Column(name = "course_term")
    private String courseTerm;
}
