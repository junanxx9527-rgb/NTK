package com.campushub.common.error;

/** 业务规则违例（→ HTTP 400）。 */
public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
