package com.openbanking.platform.dto.response;

import lombok.Builder;

@Builder
public record FieldErrorDetail(
        String field,
        String reason
) {
}
