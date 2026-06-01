package com.campushub.auth;

/** 令牌无效（格式错误 / 签名不符 / 过期）。 */
public class JwtException extends RuntimeException {
    public JwtException(String message) {
        super(message);
    }
}
