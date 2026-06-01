package com.campushub.auth;

import com.campushub.common.error.DomainException;
import com.campushub.common.error.ForbiddenException;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.repo.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 登录换取 JWT。
 * 原型阶段：用「学号/工号 + 统一开发口令」校验（口令见 app.auth.dev-password）。
 * 生产应替换为按用户存储的密码哈希校验（如 BCrypt），并接入实名权威源。
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AppUserRepository userRepo;
    private final JwtService jwt;
    private final String devPassword;

    public AuthController(AppUserRepository userRepo, JwtService jwt,
                          @Value("${app.auth.dev-password:campus123}") String devPassword) {
        this.userRepo = userRepo;
        this.jwt = jwt;
        this.devPassword = devPassword;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String userNo = body.get("userNo");
        String password = body.get("password");
        if (userNo == null || userNo.isBlank() || password == null) {
            throw new DomainException("请提供 userNo 与 password");
        }
        if (!devPassword.equals(password)) {
            throw new ForbiddenException("账号或口令不正确");
        }
        AppUser u = userRepo.findByUserNo(userNo)
                .orElseThrow(() -> new ForbiddenException("账号或口令不正确"));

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
