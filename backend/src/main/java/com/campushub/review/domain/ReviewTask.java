package com.campushub.review.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * 审核任务：由审核路由引擎按风险分生成（仅 ONE/MULTI 档进入）。
 * 含 SLA(due_at) 与超时升级来源(escalated_from)。
 */
@Entity
@Table(name = "review_task")
@Getter
@Setter
@NoArgsConstructor
public class ReviewTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** CONTENT | GRANT */
    @Column(name = "target_type", nullable = false)
    private String targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "reviewer_id", nullable = false)
    private Long reviewerId;

    /** ONE | MULTI */
    @Column(name = "review_mode", nullable = false)
    private String reviewMode;

    @Column(name = "due_at")
    private OffsetDateTime dueAt;

    @Column(name = "escalated_from")
    private Long escalatedFrom;

    /** PENDING | APPROVED | REJECTED */
    @Column(nullable = false)
    private String status = "PENDING";

    private String comment;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;
}
