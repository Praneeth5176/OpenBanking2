package com.openbanking.platform.controller;

import com.openbanking.platform.dto.payment.PaymentRequest;
import com.openbanking.platform.dto.payment.PaymentResponse;
import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.entity.Payment;
import com.openbanking.platform.service.PaymentService;
import com.openbanking.platform.util.ApiResponses;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> createPayment(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-Client-Id", required = false) UUID clientId,
            @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(tenantId, userId, clientId, request);
        return ApiResponses.success("Payment processed", response);
    }

    @GetMapping("/{paymentId}")
    public ApiResponse<PaymentResponse> getPayment(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID paymentId) {
        PaymentResponse response = paymentService.getPaymentById(tenantId, paymentId);
        return ApiResponses.success("Payment retrieved", response);
    }

    @PostMapping("/{paymentId}/cancel")
    public ApiResponse<PaymentResponse> cancelPayment(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID paymentId) {
        PaymentResponse response = paymentService.cancelPayment(tenantId, paymentId);
        return ApiResponses.success("Payment cancelled", response);
    }

    @GetMapping
    public ApiResponse<List<PaymentResponse>> getPayments(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @RequestParam(required = false) com.openbanking.platform.entity.enums.PaymentStatus status,
            @RequestParam(required = false) String currency) {
        
        Specification<Payment> spec = Specification.where(null);
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (currency != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("currency"), currency));
        }

        List<PaymentResponse> response = paymentService.getPayments(tenantId, spec);
        return ApiResponses.success("Payments retrieved", response);
    }
}
