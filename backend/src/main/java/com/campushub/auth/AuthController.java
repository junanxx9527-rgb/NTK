package com.campushub.auth;

import com.campushub.authority.service.AuthorityService;
import com.campushub.common.audit.AuditService;
import com.campushub.common.error.DomainException;
import com.campushub.common.error.ForbiddenException;
import com.campushub.identity.domain.AppUser;
import com.campushub.identity.repo.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

/**
 * 鉴权：登录换取 JWT、修改本人口令、管理员重置他人口令。
 * 口令以 BCrypt 哈希存储于 app_user.password_hash；演示账号初始口令由 seed.sql 写入（见 README）。
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final int MIN_PASSWORD_LEN = 6;
    private static final String TEMP_ALPHABET = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppUserRepository userRepo;
    private final JwtService jwt;
    private final PasswordEncoder encoder;
    private final AuthorityService authorityService;
    private final AuditService audit;

    public AuthController(AppUserRepository userRepo, JwtService jwt, PasswordEncoder encoder,
                          AuthorityService authorityService, AuditService audit) {
        this.userRepo = userRepo;
        this.jwt = jwt;
        this.encoder = encoder;
        this.authorityService = authorityService;
        this.audit = audit;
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

    /** 修改本人口令：校验原口令，新口令不得与原口令相同。 */
    @PostMapping("/change-password")
    public Map<String, Object> changePassword(@CurrentUser Long userId,
                                              @RequestBody Map<String, String> body) {
        String oldPw = body.get("oldPassword");
        String newPw = body.get("newPassword");
        validateNewPassword(newPw);
        AppUser u = userRepo.findById(userId)
                .orElseThrow(() -> new ForbiddenException("用户不存在"));
        if (u.getPasswordHash() == null || oldPw == null || !encoder.matches(oldPw, u.getPasswordHash())) {
            throw new ForbiddenException("原口令不正确");
        }
        if (encoder.matches(newPw, u.getPasswordHash())) {
            throw new DomainException("新口令不能与原口令相同");
        }
        u.setPasswordHash(encoder.encode(newPw));
        userRepo.save(u);
        audit.log(userId, "PASSWORD_CHANGE", "USER", userId, null);
        return Map.of("ok", true);
    }

    /**
     * 重置他人口令：仅校长级（持有根授权 grantedBy=null）可操作。
     * 不传 newPassword 时生成临时口令，仅回给有权操作者用于线下转达。
     */
    @PostMapping("/reset-password")
    public Map<String, Object> resetPassword(@CurrentUser Long operatorId,
                                             @RequestBody Map<String, String> body) {
        boolean isRoot = authorityService.effectiveGrants(operatorId).stream()
                .anyMatch(g -> g.getGrantedBy() == null);
        if (!isRoot) {
            throw new ForbiddenException("仅校长级（根授权）可重置他人口令");
        }
        String userNo = body.get("userNo");
        if (userNo == null || userNo.isBlank()) {
            throw new DomainException("请提供 userNo");
        }
        AppUser target = userRepo.findByUserNo(userNo)
                .orElseThrow(() -> new DomainException("目标账号不存在"));

        String newPw = body.get("newPassword");
        boolean generated = newPw == null || newPw.isBlank();
        if (generated) newPw = genTempPassword();
        else validateNewPassword(newPw);

        target.setPasswordHash(encoder.encode(newPw));
        userRepo.save(target);
        audit.log(operatorId, "PASSWORD_RESET", "USER", target.getId(), Map.of("targetUserNo", userNo));

        Map<String, Object> res = new HashMap<>();
        res.put("ok", true);
        res.put("userNo", userNo);
        if (generated) res.put("temporaryPassword", newPw); // 仅明文回传一次，供管理员转达
        return res;
    }

    private void validateNewPassword(String pw) {
        if (pw == null || pw.length() < MIN_PASSWORD_LEN) {
            throw new DomainException("新口令至少 " + MIN_PASSWORD_LEN + " 位");
        }
    }

    private String genTempPassword() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(TEMP_ALPHABET.charAt(RANDOM.nextInt(TEMP_ALPHABET.length())));
        }
        return sb.toString();
    }
}
