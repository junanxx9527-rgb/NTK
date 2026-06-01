package com.campushub.urgency.service;

import com.campushub.common.audit.AuditService;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.urgency.domain.UrgencyFeedback;
import com.campushub.urgency.domain.UrgencyQuota;
import com.campushub.urgency.repo.UrgencyFeedbackRepository;
import com.campushub.urgency.repo.UrgencyQuotaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 接收侧"此条不该紧急"反馈，含防刷：
 * 主键(content,user)保证一人一票；独立反馈用户数达阈值才扣发布者紧急信用分。
 */
@Service
public class UrgencyFeedbackService {

    private static final long CREDIT_THRESHOLD = 3;   // 独立用户数阈值
    private static final short CREDIT_PENALTY = 10;

    private final UrgencyFeedbackRepository feedbackRepo;
    private final ContentItemRepository contentRepo;
    private final UrgencyQuotaRepository quotaRepo;
    private final AuditService audit;

    public UrgencyFeedbackService(UrgencyFeedbackRepository feedbackRepo, ContentItemRepository contentRepo,
                                  UrgencyQuotaRepository quotaRepo, AuditService audit) {
        this.feedbackRepo = feedbackRepo;
        this.contentRepo = contentRepo;
        this.quotaRepo = quotaRepo;
        this.audit = audit;
    }

    @Transactional
    public void flag(Long userId, Long contentId) {
        ContentItem c = contentRepo.findById(contentId).orElseThrow();
        UrgencyFeedback fb = new UrgencyFeedback();
        fb.setContentId(contentId);
        fb.setUserId(userId);
        feedbackRepo.save(fb);   // 主键去重：重复提交不增加计数

        long distinct = feedbackRepo.countByContentId(contentId);
        if (distinct == CREDIT_THRESHOLD) {  // 仅在达阈值的那一刻扣一次
            String week = UrgencyQuotaService.currentWeek();
            Long pub = c.getPublisherId();
            UrgencyQuota.PK pk = new UrgencyQuota.PK();
            pk.setPublisherId(pub);
            pk.setWeek(week);
            quotaRepo.findById(pk).ifPresent(q -> {
                q.setCredit((short) Math.max(0, q.getCredit() - CREDIT_PENALTY));
                quotaRepo.save(q);
            });
            audit.log(null, "URGENCY_CREDIT_PENALTY", "CONTENT", contentId,
                    Map.of("publisher", pub, "distinctFeedback", distinct));
        }
    }
}
