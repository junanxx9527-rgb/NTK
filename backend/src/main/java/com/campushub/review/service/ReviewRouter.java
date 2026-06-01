package com.campushub.review.service;

import com.campushub.authority.domain.AuthorityGrant;
import com.campushub.authority.repo.AuthorityGrantRepository;
import com.campushub.common.audit.AuditService;
import com.campushub.content.domain.AudienceRule;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.AudienceRuleRepository;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.identity.domain.OrgNode;
import com.campushub.identity.repo.OrgNodeRepository;
import com.campushub.notify.service.NotifyService;
import com.campushub.review.domain.ReviewTask;
import com.campushub.review.repo.ReviewTaskRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * 审核路由引擎：按「合并去重受众 × 紧急度 × 类别敏感度」算风险分，路由四档：
 *   SELF 免审·抽查 / FILE 备案·即时 / ONE 单级前置审 / MULTI 多级前置审。
 * 含：防拆分规避（24h 累计闸门）、紧急 SLA、特急先发后审、就近上级审核者指派。
 *
 * 阈值见《技术架构方案.md》附录B（待真实数据标定）。
 */
@Service
public class ReviewRouter {

    private static final List<String> SENSITIVE = List.of("党务", "团务");
    private static final long LARGE_AUDIENCE = 120;   // 触发 ONE 的受众规模
    private static final long SPLIT_GUARD = 300;      // 24h 累计防拆分闸门
    private static final int URGENT_SLA_MINUTES = 30; // 紧急审核 SLA

    private final ContentItemRepository contentRepo;
    private final AudienceRuleRepository ruleRepo;
    private final OrgNodeRepository orgRepo;
    private final AuthorityGrantRepository grantRepo;
    private final ReviewTaskRepository reviewRepo;
    private final NotifyService notifyService;
    private final AuditService audit;

    public ReviewRouter(ContentItemRepository contentRepo, AudienceRuleRepository ruleRepo,
                        OrgNodeRepository orgRepo, AuthorityGrantRepository grantRepo,
                        ReviewTaskRepository reviewRepo, NotifyService notifyService, AuditService audit) {
        this.contentRepo = contentRepo;
        this.ruleRepo = ruleRepo;
        this.orgRepo = orgRepo;
        this.grantRepo = grantRepo;
        this.reviewRepo = reviewRepo;
        this.notifyService = notifyService;
        this.audit = audit;
    }

    public void routeNewContent(ContentItem c) {
        routeNewContent(c, false);
    }

    /** 对新建内容做风险路由，落定 status / risk_level，必要时建审核任务。
     *  dlpForceReview：内容含高敏感信息（如身份证）→ 即便低风险也强制前置审。 */
    public void routeNewContent(ContentItem c, boolean dlpForceReview) {
        String risk = computeRisk(c);
        if (dlpForceReview && ("SELF".equals(risk) || "FILE".equals(risk))) {
            risk = "ONE";
            audit.log(c.getPublisherId(), "RISK_BUMP_DLP", "CONTENT", c.getId(), null);
        }
        c.setRiskLevel(risk);

        // 特急：先发后审（白名单授权者，由上层校验），立即发布 + 事后追认任务
        if (c.isEmergency()) {
            publishNow(c);
            createReview(c, "ONE", false, "EMERGENCY_POST_AUDIT");
            audit.log(c.getPublisherId(), "CONTENT_EMERGENCY_PUBLISH", "CONTENT", c.getId(),
                    Map.of("risk", risk));
            return;
        }

        switch (risk) {
            case "SELF" -> {                 // 免审·事后抽查
                publishNow(c);
            }
            case "FILE" -> {                 // 备案·即时生效
                publishNow(c);
                audit.log(c.getPublisherId(), "CONTENT_FILE", "CONTENT", c.getId(), Map.of("risk", risk));
            }
            case "ONE", "MULTI" -> {         // 前置审
                Long reviewer = nearestSuperior(c.getPublisherId());
                if (reviewer == null) {
                    // 顶级发布者无上级 → 免前置审但全量留痕（与分封 bootstrap 一致）
                    publishNow(c);
                    audit.log(c.getPublisherId(), "CONTENT_TOP_AUTOPUBLISH", "CONTENT", c.getId(),
                            Map.of("risk", risk));
                } else {
                    c.setStatus("PENDING");
                    contentRepo.save(c);
                    boolean urgent = "URGENT".equals(c.getUrgency());
                    createReview(c, risk, urgent, "PRE_AUDIT");
                }
            }
            default -> publishNow(c);
        }
    }

    /** 计算风险档。 */
    private String computeRisk(ContentItem c) {
        if (SENSITIVE.contains(c.getCategory())) return "MULTI";

        String broadest = broadestOrgType(c.getId());
        long recipients = contentRepo.countRecipients(c.getId());

        String route;
        if ("SCHOOL".equals(broadest)) {
            route = "MULTI";
        } else if ("URGENT".equals(c.getUrgency()) || "COLLEGE".equals(broadest) || recipients > LARGE_AUDIENCE) {
            route = "ONE";
        } else if ("IMPORTANT".equals(c.getUrgency())) {
            route = "FILE";
        } else {
            route = "SELF";
        }

        // 防拆分：24h 累计受众逼近闸门时升一档
        long recent = contentRepo.countRecentByPublisher(c.getPublisherId());
        if (recent * Math.max(recipients, 1) > SPLIT_GUARD && ("SELF".equals(route) || "FILE".equals(route))) {
            route = "ONE";
            audit.log(c.getPublisherId(), "RISK_BUMP_ANTISPLIT", "CONTENT", c.getId(),
                    Map.of("recent24h", recent, "recipients", recipients));
        }
        return route;
    }

    /** 内容各规则涉及的最宽组织类型：SCHOOL > COLLEGE > CLASS（无 org 规则视作 CLASS 级）。 */
    private String broadestOrgType(Long contentId) {
        String broadest = "CLASS";
        for (AudienceRule r : ruleRepo.findByContentId(contentId)) {
            if (r.getOrgId() == null) continue;
            OrgNode n = orgRepo.findById(r.getOrgId()).orElse(null);
            if (n == null) continue;
            if ("SCHOOL".equals(n.getType())) return "SCHOOL";
            if ("COLLEGE".equals(n.getType())) broadest = "COLLEGE";
        }
        return broadest;
    }

    /** 就近上级审核者：取发布者授权链上的直接上级（grantedBy）。顶级返回 null。 */
    private Long nearestSuperior(Long publisherId) {
        List<AuthorityGrant> grants = grantRepo.findByGranteeIdAndStatus(publisherId, "ACTIVE");
        return grants.stream().map(AuthorityGrant::getGrantedBy)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    private void publishNow(ContentItem c) {
        c.setStatus("PUBLISHED");
        c.setPublishedAt(OffsetDateTime.now());
        contentRepo.save(c);
        notifyService.onPublished(c);   // 触达：URGENT/需回执 → 写期扇出
    }

    private void createReview(ContentItem c, String mode, boolean urgent, String kind) {
        ReviewTask t = new ReviewTask();
        t.setTargetType("CONTENT");
        t.setTargetId(c.getId());
        t.setReviewerId(nearestSuperior(c.getPublisherId()));
        t.setReviewMode("MULTI".equals(mode) ? "MULTI" : "ONE");
        if (urgent) t.setDueAt(OffsetDateTime.now().plusMinutes(URGENT_SLA_MINUTES));
        reviewRepo.save(t);
        audit.log(c.getPublisherId(), "REVIEW_TASK_CREATE", "CONTENT", c.getId(),
                Map.of("mode", t.getReviewMode(), "kind", kind, "reviewer", String.valueOf(t.getReviewerId())));
    }
}
