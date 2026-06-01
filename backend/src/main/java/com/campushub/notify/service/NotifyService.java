package com.campushub.notify.service;

import com.campushub.audience.service.AudienceMatchService;
import com.campushub.common.audit.AuditService;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.notify.domain.Delivery;
import com.campushub.notify.domain.NotifyPref;
import com.campushub.notify.repo.DeliveryRepository;
import com.campushub.notify.repo.NotifyPrefRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

/**
 * 触达策略引擎（所有出站提醒的唯一出口）：紧急度 × 时效 决策。
 *  - URGENT/需回执 内容发布即写期扇出 delivery（送达保证）。
 *  - 接收端告警 = URGENT 横幅 + 临期(任务截止/事件)提醒；遵从打扰偏好；可一次性消除。
 */
@Service
public class NotifyService {

    private final ContentItemRepository contentRepo;
    private final DeliveryRepository deliveryRepo;
    private final NotifyPrefRepository prefRepo;
    private final AudienceMatchService audienceMatch;
    private final AuditService audit;

    public NotifyService(ContentItemRepository contentRepo, DeliveryRepository deliveryRepo,
                         NotifyPrefRepository prefRepo, AudienceMatchService audienceMatch, AuditService audit) {
        this.contentRepo = contentRepo;
        this.deliveryRepo = deliveryRepo;
        this.prefRepo = prefRepo;
        this.audienceMatch = audienceMatch;
        this.audit = audit;
    }

    /** 内容发布后回调：URGENT 或 需回执 → 写期扇出，逐用户建投递记录（送达保证）。 */
    @Transactional
    public void onPublished(ContentItem c) {
        boolean needFanout = "URGENT".equals(c.getUrgency()) || !"NONE".equals(c.getReceiptLevel());
        if (!needFanout) return;
        Set<Long> existing = new HashSet<>();
        for (Delivery d : deliveryRepo.findByContentId(c.getId())) existing.add(d.getUserId());
        int created = 0;
        for (Long uid : contentRepo.findRecipientIds(c.getId())) {
            if (existing.contains(uid)) continue;
            Delivery d = new Delivery();
            d.setContentId(c.getId());
            d.setUserId(uid);
            d.setChannel("INAPP");
            d.setState("DELIVERED");   // 模拟站内即达；真实环境异步推送回写
            deliveryRepo.save(d);
            created++;
        }
        audit.log(c.getPublisherId(), "FANOUT", "CONTENT", c.getId(),
                Map.of("recipients", created, "urgency", c.getUrgency(), "receipt", c.getReceiptLevel()));
    }

    /** 当前用户的告警：URGENT 横幅 + 临期提醒（已消除的不再出现）。 */
    public List<Map<String, Object>> alertsFor(Long userId) {
        NotifyPref pref = prefRepo.findById(userId).orElse(null);
        Set<Long> dismissed = new HashSet<>();
        for (Delivery d : deliveryRepo.findByUserIdAndState(userId, "READ")) dismissed.add(d.getContentId());

        List<Map<String, Object>> alerts = new ArrayList<>();
        OffsetDateTime now = OffsetDateTime.now();
        for (ContentItem c : audienceMatch.visibleFor(userId, null)) {
            if (dismissed.contains(c.getId())) continue;
            boolean muted = pref != null && pref.getMuteCategories().contains(c.getCategory());

            if ("URGENT".equals(c.getUrgency())) {
                // 紧急穿透静音（教务/紧急/回执不可关）
                alerts.add(alert(c, "URGENT_BANNER"));
            } else if (c.getTimeAt() != null && !muted) {
                // 临期兜底：截止/事件前 24h 内（事件型 remind_before 精确化留待后续）
                if (now.isBefore(c.getTimeAt()) && now.isAfter(c.getTimeAt().minusHours(24))) {
                    alerts.add(alert(c, "DEADLINE_SOON"));
                }
            }
        }
        return alerts;
    }

    private Map<String, Object> alert(ContentItem c, String kind) {
        return Map.of("contentId", c.getId(), "title", c.getTitle(),
                "category", c.getCategory(), "urgency", c.getUrgency(), "kind", kind);
    }

    /** 一次性消除告警：标记该用户对该内容的 INAPP 投递为 READ。 */
    @Transactional
    public void dismiss(Long userId, Long contentId) {
        Delivery.PK pk = new Delivery.PK();
        pk.setContentId(contentId);
        pk.setUserId(userId);
        pk.setChannel("INAPP");
        Delivery d = deliveryRepo.findById(pk).orElseGet(() -> {
            Delivery n = new Delivery();
            n.setContentId(contentId);
            n.setUserId(userId);
            n.setChannel("INAPP");
            return n;
        });
        d.setState("READ");
        deliveryRepo.save(d);
    }

    public NotifyPref getPref(Long userId) {
        return prefRepo.findById(userId).orElseGet(() -> {
            NotifyPref p = new NotifyPref();
            p.setUserId(userId);
            return p;
        });
    }

    @Transactional
    public NotifyPref savePref(Long userId, NotifyPref incoming) {
        incoming.setUserId(userId);
        return prefRepo.save(incoming);
    }
}
