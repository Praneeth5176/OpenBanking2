package com.openbanking.platform.dto.dashboard;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TrendResponse {
    private String value;
    private String direction; // "up" or "down"
    private String label;
}
