package com.campushub.common.web;

import com.campushub.identity.repo.AppUserRepository;
import com.campushub.identity.repo.OrgNodeRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 健康检查：验证应用启动、数据库连通、Flyway 迁移建表成功。
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final OrgNodeRepository orgNodeRepository;
    private final AppUserRepository appUserRepository;

    public HealthController(OrgNodeRepository orgNodeRepository, AppUserRepository appUserRepository) {
        this.orgNodeRepository = orgNodeRepository;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "app", "校内信息中枢",
                "version", "0.3.0",
                "orgNodes", orgNodeRepository.count(),
                "users", appUserRepository.count()
        );
    }
}
