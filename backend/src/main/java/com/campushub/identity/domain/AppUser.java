package com.campushub.identity.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * 用户。结构化归属（school/college/class）与实名状态为硬性属性，
 * 业务侧只读，写入归权威同步源（见 §2.1 防篡改）。
 */
@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "real_name", nullable = false)
    private String realName;

    /** 学号 / 工号 */
    @Column(name = "user_no", unique = true)
    private String userNo;

    private String phone;

    /** BCrypt 口令哈希；NULL 表示尚未设置口令、不可登录。@JsonIgnore 确保绝不随序列化外发。 */
    @JsonIgnore
    @Column(name = "password_hash")
    private String passwordHash;

    /** 实名认证：持有发布授权的前置硬条件 */
    @Column(nullable = false)
    private boolean verified = false;

    @Column(name = "school_id")
    private Long schoolId;

    @Column(name = "college_id")
    private Long collegeId;

    /** 可空：研究生/留学生/旁听等边界人群 */
    @Column(name = "class_id")
    private Long classId;

    /** 兜底挂靠节点（人人必须挂在 org 树某节点） */
    @Column(name = "home_org_id", nullable = false)
    private Long homeOrgId;

    /** PENDING 待报到 | ACTIVE 在校 | LEFT 已离校 */
    @Column(nullable = false)
    private String lifecycle = "ACTIVE";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
