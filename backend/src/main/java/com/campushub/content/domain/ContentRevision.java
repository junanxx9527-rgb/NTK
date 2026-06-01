package com.campushub.content.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 更正版本：改通知留版本。关键字段变更触发更正广播 / STRONG 回执重置。
 */
@Entity
@Table(name = "content_revision")
@Getter
@Setter
@NoArgsConstructor
public class ContentRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(nullable = false)
    private int version;

    private String body;

    @Column(name = "time_at")
    private OffsetDateTime timeAt;

    /** 本次变更字段，如 {time_at, body} */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "changed_fields", columnDefinition = "text[]", nullable = false)
    private List<String> changedFields;

    @Column(name = "editor_id", nullable = false)
    private Long editorId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
