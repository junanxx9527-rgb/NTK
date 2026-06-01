package com.campushub.urgency.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** 应急期：校级豁免，限范围限时放开紧急配额。 */
@Entity
@Table(name = "emergency_window")
@Getter
@Setter
@NoArgsConstructor
public class EmergencyWindow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "scope_org_id", nullable = false)
    private Long scopeOrgId;

    @Column(name = "declared_by", nullable = false)
    private Long declaredBy;

    @Column(name = "start_at", nullable = false)
    private OffsetDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private OffsetDateTime endAt;

    @Column(nullable = false)
    private String reason;
}
