package com.openbanking.platform.service;

import com.openbanking.platform.util.TraceIdHolder;
import org.springframework.stereotype.Service;

@Service
public class TraceIdService {

    public String currentTraceId() {
        return TraceIdHolder.getTraceId();
    }
}
