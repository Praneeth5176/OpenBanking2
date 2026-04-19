package com.openbanking.platform.controller;

import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.util.TraceIdHolder;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/platform")
public class PlatformHealthController {

    @GetMapping("/ping")
    public ResponseEntity<ApiResponse<Map<String, String>>> ping() {
        return ResponseEntity.ok(ApiResponse.success(
                "Platform backend is up",
                Map.of("service", "open-banking-platform"),
                TraceIdHolder.getTraceId()
        ));
    }
}
