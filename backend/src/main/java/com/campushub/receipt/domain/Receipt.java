package com.campushub.receipt.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/** 回执：LIGHT 进栏点确认 / STRONG 详情勾选"已阅知悉"。 */
@Entity
@Table(name = "receipt")
@IdClass(Receipt.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class Receipt {

    @Id
    @Column(name = "content_id")
    private Long contentId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    /** LIGHT | STRONG */
    @Column(nullable = false)
    private String level;

    @Column(name = "confirmed_at", insertable = false, updatable = false)
    private OffsetDateTime confirmedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PK implements Serializable {
        private Long contentId;
        private Long userId;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(contentId, pk.contentId) && Objects.equals(userId, pk.userId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(contentId, userId);
        }
    }
}
