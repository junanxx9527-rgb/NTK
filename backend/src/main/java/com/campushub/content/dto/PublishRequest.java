package com.campushub.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 标准化发布请求（四步必填 + 受众规则 + 紧急度 + 回执强度）。
 */
public record PublishRequest(
        @NotBlank String category,          // ① 分类
        @NotBlank String title,             // ③ 标题
        @NotBlank String body,              // ④ 正文
        OffsetDateTime periodStart,         // ② 时间范围
        OffsetDateTime periodEnd,
        String timeType,                    // NONE | TASK_DEADLINE | EVENT_TIME
        OffsetDateTime timeAt,
        String remindBefore,                // 事件型提前量，如 '2 hours'
        @NotBlank String urgency,           // NORMAL | IMPORTANT | URGENT
        String urgencyReason,
        String receiptLevel,                // NONE | LIGHT | STRONG
        boolean emergency,
        Long onBehalfOf,                    // 代发署名人
        List<Long> coPublishers,            // 联合发文
        @NotEmpty List<AudienceRuleDto> rules
) {
    public record AudienceRuleDto(
            Long orgId,
            List<String> requireTags,
            Long courseTeacherId,
            String courseSubject,
            String courseTerm
    ) {}
}
