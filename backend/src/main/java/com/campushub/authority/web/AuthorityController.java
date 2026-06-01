package com.campushub.authority.web;

import com.campushub.authority.domain.AuthorityGrant;
import com.campushub.authority.dto.GrantRequest;
import com.campushub.authority.service.AuthorityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 发布权分封接口。当前用户经 X-User-Id 头模拟（生产换 JWT）。
 */
@RestController
@RequestMapping("/api/v1")
public class AuthorityController {

    private final AuthorityService authorityService;

    public AuthorityController(AuthorityService authorityService) {
        this.authorityService = authorityService;
    }

    /** 我持有的有效授权（并集范围）。 */
    @GetMapping("/me/grants")
    public List<AuthorityGrant> myGrants(@RequestHeader("X-User-Id") Long userId) {
        return authorityService.effectiveGrants(userId);
    }

    /** 向下级分封（PENDING，待上级审核生效）。 */
    @PostMapping("/grants")
    public AuthorityGrant grant(@RequestHeader("X-User-Id") Long userId,
                                @Valid @RequestBody GrantRequest req) {
        return authorityService.grant(userId, req);
    }

    /** 审核通过授权。 */
    @PostMapping("/grants/{id}/approve")
    public AuthorityGrant approve(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return authorityService.approveGrant(userId, id);
    }

    /** 收回授权（级联失效下级）。 */
    @PostMapping("/grants/{id}/revoke")
    public void revoke(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        authorityService.revoke(userId, id);
    }
}
