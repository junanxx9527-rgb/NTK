package com.campushub.urgency.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;

/** 紧急配额台账：base+受众加权，超额降级；credit 为紧急信用分。 */
@Entity
@Table(name = "urgency_quota")
@IdClass(UrgencyQuota.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class UrgencyQuota {

    @Id
    @Column(name = "publisher_id")
    private Long publisherId;

    /** ISO 周，如 2026-W23 */
    @Id
    private String week;

    @Column(name = "base_quota", nullable = false)
    private short baseQuota = 2;

    @Column(name = "audience_bonus", nullable = false)
    private short audienceBonus = 0;

    @Column(nullable = false)
    private short used = 0;

    @Column(nullable = false)
    private short credit = 100;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PK implements Serializable {
        private Long publisherId;
        private String week;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(publisherId, pk.publisherId) && Objects.equals(week, pk.week);
        }

        @Override
        public int hashCode() {
            return Objects.hash(publisherId, week);
        }
    }
}
