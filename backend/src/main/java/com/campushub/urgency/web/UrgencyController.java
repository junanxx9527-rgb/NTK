package com.campushub.urgency.web;
import com.campushub.auth.CurrentUser;

import com.campushub.urgency.domain.UrgencyQuota;
import com.campushub.urgency.service.UrgencyFeedbackService;
import com.campushub.urgency.service.UrgencyQuotaService;
import org.springframework.web.bind.annotation.*;

/** 紧急度治理：配额台账 + "不该紧急"反馈。 */
@RestController
@RequestMapping("/api/v1")
public class UrgencyController {

    private final UrgencyQuotaService quotaService;
    private final UrgencyFeedbackService feedbackService;

    public UrgencyController(UrgencyQuotaService quotaService, UrgencyFeedbackService feedbackService) {
        this.quotaService = quotaService;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/me/urgency-quota")
    public UrgencyQuota myQuota(@CurrentUser Long userId) {
        return quotaService.getQuota(userId);
    }

    /** 接收侧反馈"此条不该紧急"。 */
    @PostMapping("/content/{id}/flag-urgency")
    public void flag(@CurrentUser Long userId, @PathVariable Long id) {
        feedbackService.flag(userId, id);
    }
}
