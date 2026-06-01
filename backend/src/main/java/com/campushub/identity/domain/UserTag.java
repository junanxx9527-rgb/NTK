package com.campushub.identity.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * 身份标志 + 角色标签（团员 / 入党积极分子 / ROLE_TEACHER ...）。
 * 用户不可写：写入仅来自受信同步源，业务接口只读。
 */
@Entity
@Table(name = "user_tag")
@IdClass(UserTag.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class UserTag {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "tag_key")
    private String tagKey;

    @Column(name = "tag_value", nullable = false)
    private String tagValue = "true";

    /** 权威来源系统，审计用 */
    @Column(nullable = false)
    private String source;

    @Column(name = "synced_at", insertable = false, updatable = false)
    private OffsetDateTime syncedAt;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PK implements Serializable {
        private Long userId;
        private String tagKey;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(userId, pk.userId) && Objects.equals(tagKey, pk.tagKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, tagKey);
        }
    }
}
