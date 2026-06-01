package com.campushub.notify.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;
import java.util.List;

/**
 * 用户打扰偏好：免打扰时段 + 分级静音。
 * 边界：活动/竞赛可静音；教务/紧急/回执不可关；特急穿透免打扰时段。
 */
@Entity
@Table(name = "notify_pref")
@Getter
@Setter
@NoArgsConstructor
public class NotifyPref {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "quiet_start")
    private LocalTime quietStart;

    @Column(name = "quiet_end")
    private LocalTime quietEnd;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "mute_categories", columnDefinition = "text[]", nullable = false)
    private List<String> muteCategories = List.of();
}
