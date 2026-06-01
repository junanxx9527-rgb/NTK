package com.campushub.common.error;

/** 越权（越级/超范围/超类）→ HTTP 403。 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
