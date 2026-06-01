package com.campushub.urgency.service;

import com.campushub.common.audit.AuditService;
import com.campushub.content.domain.AudienceRule;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.AudienceRuleRepository;
import com.campushub.urgency.domain.UrgencyQuota;
import com.campushub.urgency.repo.EmergencyWindowRepository;
import com.campushub.urgency.repo.UrgencyQuotaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.temporal.IsoFields;
import java.util.Map;

/**
 * 紧急配额闭环：每发布者每周 URGENT 额度 = base + 受众加权；
 * 超额返回 false（调用方降级为 IMPORTANT）；应急期(emergency_window)内豁免。
 */
@Service
public class UrgencyQuotaService {

    private final UrgencyQuotaRepository quotaRepo;
    private final EmergencyWindowRepository windowRepo;
    private final AudienceRuleRepository ruleRepo;
    private final AuditService audit;

    public UrgencyQuotaService(UrgencyQuotaRepository quotaRepo, EmergencyWindowRepository windowRepo,
                               AudienceRuleRepository ruleRepo, AuditService audit) {
        this.quotaRepo = quotaRepo;
        this.windowRepo = windowRepo;
        this.ruleRepo = ruleRepo;
        this.audit = audit;
    }

    public static String currentWeek() {
        OffsetDateTime now = OffsetDateTime.now();
        int week = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        int year = now.get(IsoFields.WEEK_BASED_YEAR);
        return "%d-W%02d".formatted(year, week);
    }

    /** 尝试消费一次 URGENT 额度。返回 true 表示允许紧急；false 表示需降级。 */
    @Transactional
    public boolean tryConsumeUrgent(Long publisherId, ContentItem content) {
        if (inEmergencyWindow(content)) {
            audit.log(publisherId, "URGENT_EXEMPT_EMERGENCY", "CONTENT", content.getId(), null);
            return true;
        }
        String week = currentWeek();
        UrgencyQuota.PK pk = new UrgencyQuota.PK();
        pk.setPublisherId(publisherId);
        pk.setWeek(week);
        UrgencyQuota q = quotaRepo.findById(pk).orElseGet(() -> {
            UrgencyQuota n = new UrgencyQuota();
            n.setPublisherId(publisherId);
            n.setWeek(week);
            return n;
        });
        int effective = q.getBaseQuota() + q.getAudienceBonus();
        if (q.getUsed() >= effective) {
            audit.log(publisherId, "URGENT_QUOTA_EXCEEDED", "CONTENT", content.getId(),
                    Map.of("used", q.getUsed(), "effective", effective));
            return false;
        }
        q.setUsed((short) (q.getUsed() + 1));
        quotaRepo.save(q);
        return true;
    }

    /** 读取某发布者本周配额台账（无则返回默认）。 */
    public UrgencyQuota getQuota(Long publisherId) {
        String week = currentWeek();
        UrgencyQuota.PK pk = new UrgencyQuota.PK();
        pk.setPublisherId(publisherId);
        pk.setWeek(week);
        return quotaRepo.findById(pk).orElseGet(() -> {
            UrgencyQuota n = new UrgencyQuota();
            n.setPublisherId(publisherId);
            n.setWeek(week);
            return n;
        });
    }

    private boolean inEmergencyWindow(ContentItem content) {
        OffsetDateTime now = OffsetDateTime.now();
        for (AudienceRule r : ruleRepo.findByContentId(content.getId())) {
            if (r.getOrgId() == null) continue;
            if (!windowRepo.findByScopeOrgIdAndStartAtBeforeAndEndAtAfter(r.getOrgId(), now, now).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
