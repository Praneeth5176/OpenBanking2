package com.openbanking.platform.util;

import java.util.UUID;

public final class TraceIdUtil {

    private TraceIdUtil() {
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String resolveOrGenerate(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return generate();
        }
        return candidate.trim();
    }
}
