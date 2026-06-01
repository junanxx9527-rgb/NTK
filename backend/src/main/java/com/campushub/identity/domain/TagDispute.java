package com.campushub.identity.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** 标签异议申诉：不可改 ≠ 不可纠错；最终仍由权威源订正。 */
@Entity
@Table(name = "tag_dispute")
@Getter
@Setter
@NoArgsConstructor
public class TagDispute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** class_id | tag:LEAGUE_MEMBER ... */
    @Column(nullable = false)
    private String field;

    @Column(name = "claimed_value")
    private String claimedValue;

    @Column(nullable = false)
    private String reason;

    /** OPEN | VERIFYING | FIXED | REJECTED */
    @Column(nullable = false)
    private String status = "OPEN";

    @Column(name = "handler_id")
    private Long handlerId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;
}
