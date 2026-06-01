package com.campushub.search.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

/** 收藏：用户主动标记重要内容（召回工具，非推荐流）。 */
@Entity
@Table(name = "bookmark")
@IdClass(Bookmark.PK.class)
@Getter
@Setter
@NoArgsConstructor
public class Bookmark {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "content_id")
    private Long contentId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PK implements Serializable {
        private Long userId;
        private Long contentId;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(userId, pk.userId) && Objects.equals(contentId, pk.contentId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, contentId);
        }
    }
}
