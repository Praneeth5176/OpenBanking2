package com.openbanking.platform.util;

import com.openbanking.platform.dto.response.ApiResponse;

public final class ApiResponses {

    private ApiResponses() {
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.success(message, data, TraceIdHolder.getTraceId());
    }
}
