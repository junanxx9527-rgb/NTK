package com.campushub.notify.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * 投递信箱（写期扇出）：仅对 URGENT + 需回执内容生成，
 * 用于送达保证（逐用户逐通道跟踪）与回执统计的稳定快照。
 */
@Entity
@Table(name = "delivery")
@IdClass(Delivery.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class Delivery {

    @Id
    @Column(name = "content_id")
    private Long contentId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    /** INAPP | PUSH | SMS */
    @Id
    private String channel;

    /** QUEUED | DELIVERED | FAILED | READ */
    @Column(nullable = false)
    private String state = "QUEUED";

    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PK implements Serializable {
        private Long contentId;
        private Long userId;
        private String channel;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(contentId, pk.contentId)
                    && Objects.equals(userId, pk.userId)
                    && Objects.equals(channel, pk.channel);
        }

        @Override
        public int hashCode() {
            return Objects.hash(contentId, userId, channel);
        }
    }
}
