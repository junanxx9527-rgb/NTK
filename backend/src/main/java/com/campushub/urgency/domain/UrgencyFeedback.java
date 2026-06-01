package com.campushub.urgency.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/** 接收侧"此条不该紧急"反馈（含防刷：扣信用需达独立用户数阈值）。 */
@Entity
@Table(name = "urgency_feedback")
@IdClass(UrgencyFeedback.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class UrgencyFeedback {

    @Id
    @Column(name = "content_id")
    private Long contentId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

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
