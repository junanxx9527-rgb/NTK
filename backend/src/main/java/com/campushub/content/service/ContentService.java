package com.campushub.content.service;

import com.campushub.authority.service.AuthorityService;
import com.campushub.common.audit.AuditService;
import com.campushub.common.error.DomainException;
import com.campushub.common.error.ForbiddenException;
import com.campushub.content.domain.AudienceRule;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.domain.ContentRevision;
import com.campushub.content.dto.PublishRequest;
import com.campushub.content.repo.AudienceRuleRepository;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.content.repo.ContentRevisionRepository;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.repo.AppUserRepository;
import com.campushub.review.service.ReviewRouter;
import com.campushub.security.DlpService;
import com.campushub.urgency.service.UrgencyQuotaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 内容发布与生命周期。
 * 发布时强制：实名前置 + 受众范围 ∈ 援引授权并集；
 * 生命周期：撤回(REVOKED)、更正(content_revision，关键字段变更触发后续广播/回执重置)。
 */
@Service
public class ContentService {

    /** 更正时触发"更正广播 / STRONG 回执重置"的关键字段 */
    private static final List<String> KEY_FIELDS = List.of("time_at", "period_start", "period_end", "body");

    private final ContentItemRepository contentRepo;
    private final AudienceRuleRepository ruleRepo;
    private final ContentRevisionRepository revisionRepo;
    private final AppUserRepository userRepo;
    private final AuthorityService authorityService;
    private final ReviewRouter reviewRouter;
    private final UrgencyQuotaService quotaService;
    private final DlpService dlpService;
    private final AuditService audit;

    public ContentService(ContentItemRepository contentRepo, AudienceRuleRepository ruleRepo,
                          ContentRevisionRepository revisionRepo, AppUserRepository userRepo,
                          AuthorityService authorityService, ReviewRouter reviewRouter,
                          UrgencyQuotaService quotaService, DlpService dlpService, AuditService audit) {
        this.contentRepo = contentRepo;
        this.ruleRepo = ruleRepo;
        this.revisionRepo = revisionRepo;
        this.userRepo = userRepo;
        this.authorityService = authorityService;
        this.reviewRouter = reviewRouter;
        this.quotaService = quotaService;
        this.dlpService = dlpService;
        this.audit = audit;
    }

    @Transactional
    public ContentItem publish(Long publisherId, PublishRequest req) {
        AppUser publisher = userRepo.findById(publisherId)
                .orElseThrow(() -> new DomainException("发布者不存在"));
        if (!publisher.isVerified()) {
            throw new DomainException("发布者需先完成实名认证");
        }
        // 类别权限：并集中须有任一授权可发该类别
        if (!authorityService.hasCategory(publisherId, req.category())) {
            throw new ForbiddenException("你无权发布该类别：" + req.category());
        }
        // 逐条受众规则做范围合法性校验（∈ 援引授权并集）
        for (PublishRequest.AudienceRuleDto r : req.rules()) {
            validateRuleScope(publisherId, req.category(), r);
        }
        if ("URGENT".equals(req.urgency()) && (req.urgencyReason() == null || req.urgencyReason().isBlank())) {
            throw new DomainException("标记紧急必须填写紧急理由");
        }

        ContentItem c = new ContentItem();
        c.setPublisherId(publisherId);
        c.setOnBehalfOf(req.onBehalfOf());
        c.setCoPublishers(req.coPublishers() == null ? List.of() : req.coPublishers());
        c.setCitedGrantIds(authorityService.effectiveGrants(publisherId).stream().map(g -> g.getId()).toList());
        c.setCategory(req.category());
        c.setTitle(req.title());
        c.setBody(req.body());
        c.setPeriodStart(req.periodStart());
        c.setPeriodEnd(req.periodEnd());
        c.setTimeType(req.timeType() == null ? "NONE" : req.timeType());
        c.setTimeAt(req.timeAt());
        c.setRemindBefore(req.remindBefore());
        c.setUrgency(req.urgency());
        c.setUrgencyReason(req.urgencyReason());
        c.setEmergency(req.emergency());
        c.setReceiptLevel(req.receiptLevel() == null ? "NONE" : req.receiptLevel());
        c.setStatus("PENDING");
        c = contentRepo.save(c);

        // 受众规则落库
        for (PublishRequest.AudienceRuleDto r : req.rules()) {
            AudienceRule ar = new AudienceRule();
            ar.setContentId(c.getId());
            ar.setOrgId(r.orgId());
            ar.setRequireTags(r.requireTags() == null ? List.of() : r.requireTags());
            ar.setCourseTeacherId(r.courseTeacherId());
            ar.setCourseSubject(r.courseSubject());
            ar.setCourseTerm(r.courseTerm());
            ruleRepo.save(ar);
        }

        // 紧急配额闭环：超额自动降级为 IMPORTANT（应急期豁免）
        if ("URGENT".equals(c.getUrgency()) && !quotaService.tryConsumeUrgent(publisherId, c)) {
            c.setUrgency("IMPORTANT");
            contentRepo.save(c);
            audit.log(publisherId, "URGENT_DOWNGRADED", "CONTENT", c.getId(), Map.of("to", "IMPORTANT"));
        }

        // DLP：敏感信息检测（命中警告，身份证等高敏感强制前置审）
        DlpService.Finding dlp = dlpService.scan(req.body());
        if (!dlp.hits().isEmpty()) {
            audit.log(publisherId, "DLP_WARNING", "CONTENT", c.getId(), Map.of("hits", dlp.hits()));
        }

        // 风险分路由（合并受众四档；DLP 高敏感强制前置审）
        reviewRouter.routeNewContent(c, dlp.highSensitive());
        audit.log(publisherId, "CONTENT_PUBLISH", "CONTENT", c.getId(),
                Map.of("category", req.category(), "urgency", req.urgency(), "status", c.getStatus()));
        return c;
    }

    private void validateRuleScope(Long publisherId, String category, PublishRequest.AudienceRuleDto r) {
        if (r.orgId() != null) {
            if (!authorityService.canPublishTo(publisherId, r.orgId(), category)) {
                throw new ForbiddenException("受众组织超出你的授权范围");
            }
        }
        if (r.courseTeacherId() != null) {
            // 教学内容只能推给自己授课的课程
            if (!r.courseTeacherId().equals(publisherId)) {
                throw new ForbiddenException("只能向自己授课的课程发布教学内容");
            }
        }
        if (r.orgId() == null && r.courseTeacherId() == null
                && (r.requireTags() == null || r.requireTags().isEmpty())) {
            throw new DomainException("受众规则不能为空（至少指定组织/标签/选课其一）");
        }
    }

    /** 撤回：PUBLISHED → REVOKED，接收端标作废可追溯。 */
    @Transactional
    public void revoke(Long operatorId, Long contentId) {
        ContentItem c = contentRepo.findById(contentId)
                .orElseThrow(() -> new DomainException("内容不存在"));
        c.setStatus("REVOKED");
        contentRepo.save(c);
        audit.log(operatorId, "CONTENT_REVOKE", "CONTENT", contentId, null);
    }

    /** 更正：新增版本；关键字段变更则标记需更正广播 / STRONG 回执重置。 */
    @Transactional
    public ContentRevision correct(Long editorId, Long contentId, String newBody, OffsetDateTime newTimeAt) {
        ContentItem c = contentRepo.findById(contentId)
                .orElseThrow(() -> new DomainException("内容不存在"));
        List<String> changed = new ArrayList<>();
        if (newBody != null && !newBody.equals(c.getBody())) { changed.add("body"); c.setBody(newBody); }
        if (newTimeAt != null && !newTimeAt.equals(c.getTimeAt())) { changed.add("time_at"); c.setTimeAt(newTimeAt); }
        if (changed.isEmpty()) throw new DomainException("没有可更正的变更");

        int newVersion = c.getCurrentVersion() + 1;
        c.setCurrentVersion(newVersion);
        contentRepo.save(c);

        ContentRevision rev = new ContentRevision();
        rev.setContentId(contentId);
        rev.setVersion(newVersion);
        rev.setBody(newBody);
        rev.setTimeAt(newTimeAt);
        rev.setChangedFields(changed);
        rev.setEditorId(editorId);
        rev = revisionRepo.save(rev);

        boolean keyChanged = changed.stream().anyMatch(KEY_FIELDS::contains);
        audit.log(editorId, "CONTENT_CORRECT", "CONTENT", contentId,
                Map.of("version", newVersion, "changed", changed, "keyChanged", keyChanged,
                        "resetStrongReceipt", keyChanged && "STRONG".equals(c.getReceiptLevel())));
        // TODO(M6): keyChanged → 触达策略引擎发更正提醒；STRONG → 重置回执要求重新确认
        return rev;
    }
}
