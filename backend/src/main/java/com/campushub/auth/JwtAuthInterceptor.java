package com.campushub.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 校验 Authorization: Bearer 令牌；通过则把 userId 写入请求属性，供
 * {@link CurrentUserArgumentResolver} 注入；否则直接 401。
 * 放行范围由 WebConfig 的 excludePathPatterns 控制（auth/health 不拦截）。
 */
public class JwtAuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USER_ID = "authUserId";

    private final JwtService jwt;

    public JwtAuthInterceptor(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) return true; // 预检放行
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            reject(res, "缺少 Bearer 令牌");
            return false;
        }
        try {
            long userId = jwt.verify(header.substring(7).trim());
            req.setAttribute(ATTR_USER_ID, userId);
            return true;
        } catch (JwtException e) {
            reject(res, e.getMessage());
            return false;
        }
    }

    private void reject(HttpServletResponse res, String msg) throws IOException {
        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"code\":401,\"message\":\"" + msg.replace("\"", "'") + "\"}");
    }
}
