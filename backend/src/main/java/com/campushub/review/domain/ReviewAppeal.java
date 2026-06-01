package com.campushub.review.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** 越级申诉复核：发布者对不当压制/驳回向上一级申诉。 */
@Entity
@Table(name = "review_appeal")
@Getter
@Setter
@NoArgsConstructor
public class ReviewAppeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(name = "appellant_id", nullable = false)
    private Long appellantId;

    @Column(nullable = false)
    private String reason;

    /** OPEN | UPHELD | DISMISSED */
    @Column(nullable = false)
    private String status = "OPEN";

    @Column(name = "decider_id")
    private Long deciderId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
