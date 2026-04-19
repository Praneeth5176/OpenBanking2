package com.openbanking.platform.dto.response;

import lombok.Builder;

@Builder
public record ApiResponse<T>(
        String status,
        String message,
        T data,
        String traceId
) {

    public static <T> ApiResponse<T> success(String message, T data, String traceId) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .message(message)
                .data(data)
                .traceId(traceId)
                .build();
    }
}
