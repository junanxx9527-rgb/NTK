package com.campushub.auth;

import com.campushub.common.error.DomainException;
import com.campushub.common.error.ForbiddenException;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.repo.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 登录换取 JWT。
 * 用「学号/工号 + 口令」校验：口令以 BCrypt 哈希存储于 app_user.password_hash。
 * 演示账号的初始口令由 seed.sql 写入（见 README）；生产由实名权威源导入各账号哈希。
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AppUserRepository userRepo;
    private final JwtService jwt;
    private final PasswordEncoder encoder;

    public AuthController(AppUserRepository userRepo, JwtService jwt, PasswordEncoder encoder) {
        this.userRepo = userRepo;
        this.jwt = jwt;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String userNo = body.get("userNo");
        String password = body.get("password");
        if (userNo == null || userNo.isBlank() || password == null) {
            throw new DomainException("请提供 userNo 与 password");
        }
        AppUser u = userRepo.findByUserNo(userNo)
                .orElseThrow(() -> new ForbiddenException("账号或口令不正确"));
        // 统一失败话术，不泄露「账号是否存在 / 是否设了口令」；哈希为空表示不可登录
        if (u.getPasswordHash() == null || !encoder.matches(password, u.getPasswordHash())) {
            throw new ForbiddenException("账号或口令不正确");
        }

        return Map.of(
                "token", jwt.issue(u.getId()),
                "tokenType", "Bearer",
                "expiresIn", jwt.expiresInSeconds(),
                "user", Map.of(
                        "id", u.getId(),
                        "realName", u.getRealName(),
                        "userNo", u.getUserNo()
                )
        );
    }
}
