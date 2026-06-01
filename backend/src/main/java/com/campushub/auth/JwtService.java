package com.campushub.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

/**
 * 轻量 HS256 JWT 签发与校验，仅用 JDK + Jackson，无第三方依赖。
 * 密钥与有效期由 app.jwt.* 提供，未配置时回退到开发默认值。
 */
@Service
public class JwtService {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final byte[] HEADER =
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8);

    private final ObjectMapper json;
    private final byte[] secret;
    private final long expSeconds;

    public JwtService(ObjectMapper json,
                      @Value("${app.jwt.secret:dev-only-change-me-please-min-32-bytes!!}") String secret,
                      @Value("${app.jwt.expires-minutes:720}") long expMinutes) {
        this.json = json;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expSeconds = expMinutes * 60;
    }

    /** 为 userId 签发令牌。 */
    public String issue(long userId) {
        try {
            long now = Instant.now().getEpochSecond();
            byte[] payload = json.writeValueAsBytes(
                    Map.of("sub", userId, "iat", now, "exp", now + expSeconds));
            String signingInput = B64.encodeToString(HEADER) + "." + B64.encodeToString(payload);
            return signingInput + "." + B64.encodeToString(hmac(signingInput));
        } catch (Exception e) {
            throw new IllegalStateException("签发令牌失败", e);
        }
    }

    /** 校验签名与过期，返回 userId；无效抛 {@link JwtException}。 */
    public long verify(String token) {
        if (token == null) throw new JwtException("缺少令牌");
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw new JwtException("令牌格式错误");

        byte[] expected = hmac(parts[0] + "." + parts[1]);
        byte[] actual;
        try { actual = B64D.decode(parts[2]); }
        catch (RuntimeException e) { throw new JwtException("签名解码失败"); }
        if (!MessageDigest.isEqual(expected, actual)) throw new JwtException("签名不匹配");

        try {
            Map<?, ?> claims = json.readValue(B64D.decode(parts[1]), Map.class);
            long exp = ((Number) claims.get("exp")).longValue();
            if (Instant.now().getEpochSecond() > exp) throw new JwtException("令牌已过期");
            return ((Number) claims.get("sub")).longValue();
        } catch (JwtException e) {
            throw e;
        } catch (Exception e) {
            throw new JwtException("载荷解析失败");
        }
    }

    public long expiresInSeconds() {
        return expSeconds;
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC 计算失败", e);
        }
    }
}
