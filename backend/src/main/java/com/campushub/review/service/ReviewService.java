package com.campushub.review.service;

import com.campushub.authority.domain.AuthorityGrant;
import com.campushub.authority.repo.AuthorityGrantRepository;
import com.campushub.authority.service.AuthorityService;
import com.campushub.common.audit.AuditService;
import com.campushub.common.error.DomainException;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.notify.service.NotifyService;
import com.campushub.review.domain.ReviewTask;
import com.campushub.review.repo.ReviewTaskRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 审核裁决 + SLA 超时升级。
 * 审核通过内容 → PUBLISHED（M6 将在此触发写期扇出/送达）。
 */
@Service
public class ReviewService {

    private final ReviewTaskRepository taskRepo;
    private final ContentItemRepository contentRepo;
    private final AuthorityGrantRepository grantRepo;
    private final AuthorityService authorityService;
    private final NotifyService notifyService;
    private final AuditService audit;

    public ReviewService(ReviewTaskRepository taskRepo, ContentItemRepository contentRepo,
                         AuthorityGrantRepository grantRepo, AuthorityService authorityService,
                         NotifyService notifyService, AuditService audit) {
        this.taskRepo = taskRepo;
        this.contentRepo = contentRepo;
        this.grantRepo = grantRepo;
        this.authorityService = authorityService;
        this.notifyService = notifyService;
        this.audit = audit;
    }

    public List<ReviewTask> pendingFor(Long reviewerId) {
        return taskRepo.findByReviewerIdAndStatus(reviewerId, "PENDING");
    }

    @Transactional
    public void approve(Long reviewerId, Long taskId) {
        ReviewTask t = loadPending(reviewerId, taskId);
        t.setStatus("APPROVED");
        t.setDecidedAt(OffsetDateTime.now());
        taskRepo.save(t);

        if ("CONTENT".equals(t.getTargetType())) {
            ContentItem c = contentRepo.findById(t.getTargetId())
                    .orElseThrow(() -> new DomainException("内容不存在"));
            // 特急的事后追认：内容已 PUBLISHED，仅记录追认；否则发布
            if (!"PUBLISHED".equals(c.getStatus())) {
                c.setStatus("PUBLISHED");
                c.setPublishedAt(OffsetDateTime.now());
                contentRepo.save(c);
                notifyService.onPublished(c);   // 触达：写期扇出
            }
            audit.log(reviewerId, "CONTENT_APPROVE", "CONTENT", c.getId(), null);
        } else if ("GRANT".equals(t.getTargetType())) {
            authorityService.approveGrant(reviewerId, t.getTargetId());
        }
    }

    @Transactional
    public void reject(Long reviewerId, Long taskId, String comment) {
        ReviewTask t = loadPending(reviewerId, taskId);
        t.setStatus("REJECTED");
        t.setComment(comment);
        t.setDecidedAt(OffsetDateTime.now());
        taskRepo.save(t);
        if ("CONTENT".equals(t.getTargetType())) {
            ContentItem c = contentRepo.findById(t.getTargetId()).orElseThrow();
            c.setStatus("REJECTED");
            contentRepo.save(c);
        }
        audit.log(reviewerId, "REVIEW_REJECT", t.getTargetType(), t.getTargetId(),
                Map.of("comment", comment == null ? "" : comment));
    }

    private ReviewTask loadPending(Long reviewerId, Long taskId) {
        ReviewTask t = taskRepo.findById(taskId)
                .orElseThrow(() -> new DomainException("审核任务不存在"));
        if (!"PENDING".equals(t.getStatus())) throw new DomainException("该任务非待审状态");
        if (!Objects.equals(t.getReviewerId(), reviewerId)) {
            throw new DomainException("你不是该任务的指派审核人");
        }
        return t;
    }

    /**
     * 紧急审核 SLA 超时自动升级：过 due_at 仍 PENDING 的任务，
     * 改派给当前审核人的上级（grantedBy），并记录升级来源。每分钟扫描。
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void escalateOverdue() {
        List<ReviewTask> overdue = taskRepo.findByStatusAndDueAtBefore("PENDING", OffsetDateTime.now());
        for (ReviewTask t : overdue) {
            Long superior = grantRepo.findByGranteeIdAndStatus(t.getReviewerId(), "ACTIVE").stream()
                    .map(AuthorityGrant::getGrantedBy).filter(Objects::nonNull).findFirst().orElse(null);
            if (superior == null || Objects.equals(superior, t.getReviewerId())) continue;
            audit.log(null, "REVIEW_ESCALATE", t.getTargetType(), t.getTargetId(),
                    Map.of("from", t.getReviewerId(), "to", superior));
            t.setEscalatedFrom(t.getReviewerId());
            t.setReviewerId(superior);
            t.setDueAt(OffsetDateTime.now().plusMinutes(30));
            taskRepo.save(t);
        }
    }
}
