package com.openbanking.platform.dto.response;

import java.util.List;
import lombok.Builder;

@Builder
public record ErrorResponse(
        String status,
        String code,
        String message,
        String traceId,
        List<FieldErrorDetail> errors
) {

    public static ErrorResponse of(
            String code,
            String message,
            String traceId,
            List<FieldErrorDetail> errors
    ) {
        return ErrorResponse.builder()
                .status("ERROR")
                .code(code)
                .message(message)
                .traceId(traceId)
                .errors(errors)
                .build();
    }
}
