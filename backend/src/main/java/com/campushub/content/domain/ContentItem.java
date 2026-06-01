package com.campushub.content.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 内容主体，贯穿全生命周期：
 * DRAFT → PENDING → APPROVED → PUBLISHED →（EXPIRED / REVOKED）。
 * 紧急度、时效(time_type)、回执强度、风险档均为一等字段。
 */
@Entity
@Table(name = "content_item")
@Getter
@Setter
@NoArgsConstructor
public class ContentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    /** 代发署名人（委托发布） */
    @Column(name = "on_behalf_of")
    private Long onBehalfOf;

    /** 联合发文的其他发布者 */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "co_publishers", columnDefinition = "bigint[]", nullable = false)
    private List<Long> coPublishers = List.of();

    /** 援引的授权集合（一人多授权并集） */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "cited_grant_ids", columnDefinition = "bigint[]", nullable = false)
    private List<Long> citedGrantIds;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String body;

    @Column(name = "period_start")
    private OffsetDateTime periodStart;

    @Column(name = "period_end")
    private OffsetDateTime periodEnd;

    /** NONE | TASK_DEADLINE | EVENT_TIME */
    @Column(name = "time_type", nullable = false)
    private String timeType = "NONE";

    @Column(name = "time_at")
    private OffsetDateTime timeAt;

    /** 事件型提前量，如 '2 hours'；写入时 cast 为 interval */
    @Column(name = "remind_before", columnDefinition = "interval")
    @ColumnTransformer(write = "?::interval")
    private String remindBefore;

    /** NORMAL | IMPORTANT | URGENT */
    @Column(nullable = false)
    private String urgency;

    @Column(name = "urgency_reason")
    private String urgencyReason;

    /** 特急：先发后审（白名单授权者） */
    @Column(nullable = false)
    private boolean emergency = false;

    /** NONE | LIGHT | STRONG */
    @Column(name = "receipt_level", nullable = false)
    private String receiptLevel = "NONE";

    /** SELF | FILE | ONE | MULTI（由审核路由引擎派生） */
    @Column(name = "risk_level")
    private String riskLevel;

    /** DRAFT|PENDING|APPROVED|PUBLISHED|REJECTED|EXPIRED|REVOKED */
    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Column(name = "ai_summary")
    private String aiSummary;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    /** 生成列，只读 */
    @Column(name = "search_text", insertable = false, updatable = false)
    private String searchText;
}
