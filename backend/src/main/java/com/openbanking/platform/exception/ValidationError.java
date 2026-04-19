package com.openbanking.platform.exception;

public record ValidationError(
        String field,
        String reason
) {
}
