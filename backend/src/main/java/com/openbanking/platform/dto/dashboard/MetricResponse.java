package com.openbanking.platform.dto.dashboard;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MetricResponse {
    private String title;
    private String value;
    private TrendResponse trend;
}
