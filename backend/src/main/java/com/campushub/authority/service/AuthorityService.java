package com.campushub.authority.service;

import com.campushub.authority.domain.AuthorityGrant;
import com.campushub.authority.dto.GrantRequest;
import com.campushub.authority.repo.AuthorityGrantRepository;
import com.campushub.common.audit.AuditService;
import com.campushub.common.error.DomainException;
import com.campushub.common.error.ForbiddenException;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.repo.AppUserRepository;
import com.campushub.identity.service.OrgService;
import com.campushub.review.domain.ReviewTask;
import com.campushub.review.repo.ReviewTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * 权限分封核心，强制三条不变量：
 *  1) 子集律：下级 scope_org ⊆ 授予者子树，categories ⊆ 授予者；
 *  2) 审核生效律：新授权 PENDING，经授予者上级审核转 ACTIVE；
 *  3) 可收回律：收回时级联失效其派生的下级授权。
 * 并支持一人多授权按 ACTIVE 并集校验。
 */
@Service
public class AuthorityService {

    private final AuthorityGrantRepository grantRepo;
    private final AppUserRepository userRepo;
    private final OrgService orgService;
    private final ReviewTaskRepository reviewRepo;
    private final AuditService audit;

    public AuthorityService(AuthorityGrantRepository grantRepo, AppUserRepository userRepo,
                            OrgService orgService, ReviewTaskRepository reviewRepo, AuditService audit) {
        this.grantRepo = grantRepo;
        this.userRepo = userRepo;
        this.orgService = orgService;
        this.reviewRepo = reviewRepo;
        this.audit = audit;
    }

    /** 某用户的全部 ACTIVE 授权（并集校验基础）。 */
    public List<AuthorityGrant> effectiveGrants(Long userId) {
        return grantRepo.findByGranteeIdAndStatus(userId, "ACTIVE");
    }

    /** 该用户的有效授权并集是否覆盖「目标组织 + 类别」。 */
    public boolean canPublishTo(Long userId, Long targetOrgId, String category) {
        return effectiveGrants(userId).stream().anyMatch(g ->
                orgService.isWithin(targetOrgId, g.getScopeOrgId())
                        && g.getScopeCategories().contains(category));
    }

    /** 该用户是否持有任一可发布该类别的有效授权（不限组织）。 */
    public boolean hasCategory(Long userId, String category) {
        return effectiveGrants(userId).stream()
                .anyMatch(g -> g.getScopeCategories().contains(category));
    }

    /**
     * 分封：校验子集律 → 建 PENDING 授权 → 指派授予者上级审核。
     * 授予者为顶级（无上级授权）时，作为 bootstrap 自动生效。
     */
    @Transactional
    public AuthorityGrant grant(Long granterId, GrantRequest req) {
        AppUser grantee = userRepo.findById(req.granteeId())
                .orElseThrow(() -> new DomainException("被授权人不存在"));
        if (!grantee.isVerified()) {
            throw new DomainException("被授权人需先完成实名认证，方可持有发布权");
        }

        List<AuthorityGrant> granterGrants = effectiveGrants(granterId);
        boolean isRoot = granterGrants.isEmpty(); // 校长 bootstrap：无上级授权

        if (!isRoot) {
            // 子集律：授予者并集须覆盖所授范围与类别
            boolean covered = granterGrants.stream().anyMatch(g ->
                    orgService.isWithin(req.scopeOrgId(), g.getScopeOrgId())
                            && g.getScopeCategories().containsAll(req.scopeCategories()));
            if (!covered) {
                throw new ForbiddenException("超出你的授权范围，不可越级、不可超范围、不可越类分封");
            }
        }

        AuthorityGrant g = new AuthorityGrant();
        g.setGranteeId(req.granteeId());
        g.setLevel(req.level());
        g.setScopeOrgId(req.scopeOrgId());
        g.setScopeCategories(req.scopeCategories());
        g.setGrantedBy(granterId);
        g.setStatus("PENDING");
        g = grantRepo.save(g);

        // 审核生效律：指派授予者的上级审核；顶级 bootstrap 直接生效
        Long superior = isRoot ? null : granterGrants.get(0).getGrantedBy();
        if (superior == null) {
            g.setStatus("ACTIVE");
            grantRepo.save(g);
            audit.log(granterId, "GRANT_AUTO_ACTIVATE", "GRANT", g.getId(),
                    Map.of("grantee", req.granteeId(), "reason", "root-bootstrap"));
        } else {
            ReviewTask t = new ReviewTask();
            t.setTargetType("GRANT");
            t.setTargetId(g.getId());
            t.setReviewerId(superior);
            t.setReviewMode("ONE");
            reviewRepo.save(t);
            audit.log(granterId, "GRANT_CREATE", "GRANT", g.getId(),
                    Map.of("grantee", req.granteeId(), "reviewer", superior));
        }
        return g;
    }

    /** 审核通过授权 → 转 ACTIVE。 */
    @Transactional
    public AuthorityGrant approveGrant(Long reviewerId, Long grantId) {
        AuthorityGrant g = grantRepo.findById(grantId)
                .orElseThrow(() -> new DomainException("授权不存在"));
        if (!"PENDING".equals(g.getStatus())) {
            throw new DomainException("该授权非待审状态");
        }
        g.setStatus("ACTIVE");
        grantRepo.save(g);
        audit.log(reviewerId, "GRANT_APPROVE", "GRANT", grantId, null);
        return g;
    }

    /** 收回授权（可收回律）：级联失效其派生的下级授权。 */
    @Transactional
    public void revoke(Long operatorId, Long grantId) {
        AuthorityGrant g = grantRepo.findById(grantId)
                .orElseThrow(() -> new DomainException("授权不存在"));
        cascadeRevoke(g, operatorId);
    }

    private void cascadeRevoke(AuthorityGrant g, Long operatorId) {
        if ("REVOKED".equals(g.getStatus())) return;
        g.setStatus("REVOKED");
        g.setRevokedAt(OffsetDateTime.now());
        grantRepo.save(g);
        audit.log(operatorId, "GRANT_REVOKE", "GRANT", g.getId(), null);
        // 级联：被授权人凭此授权下发的下级授权一并失效
        for (AuthorityGrant child : grantRepo.findByGrantedBy(g.getGranteeId())) {
            cascadeRevoke(child, operatorId);
        }
    }
}
