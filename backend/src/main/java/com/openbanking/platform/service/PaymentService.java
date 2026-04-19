package com.openbanking.platform.service;

import com.openbanking.platform.dto.payment.PaymentRequest;
import com.openbanking.platform.dto.payment.PaymentResponse;
import com.openbanking.platform.entity.Account;
import com.openbanking.platform.entity.Payment;
import com.openbanking.platform.entity.PaymentStatusHistory;
import com.openbanking.platform.entity.enums.AccountStatus;
import com.openbanking.platform.entity.enums.PaymentStatus;
import com.openbanking.platform.exception.InsufficientBalanceException;
import com.openbanking.platform.exception.InvalidPaymentStateException;
import com.openbanking.platform.exception.PaymentAlreadyProcessedException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.PaymentMapper;
import com.openbanking.platform.repository.AccountRepository;
import com.openbanking.platform.repository.PaymentRepository;
import com.openbanking.platform.repository.PaymentStatusHistoryRepository;
import com.openbanking.platform.service.AuditService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.openbanking.platform.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentStatusHistoryRepository statusHistoryRepository;
    private final AccountRepository accountRepository;
    private final ConsentService consentService;
    private final PaymentMapper paymentMapper;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;
    private final MetricsService metricsService;

    private static final List<String> SUPPORTED_CURRENCIES = List.of("USD", "EUR", "GBP");
    private static final BigDecimal DAILY_LIMIT = new BigDecimal("10000.00");

    @Transactional
    public PaymentResponse createPayment(UUID tenantId, UUID userId, UUID clientId, PaymentRequest request) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("payments.write");
        
        // 1. Idempotency Check
        return paymentRepository.findByTenantIdAndIdempotencyKey(tenantId, request.getIdempotencyKey())
                .map(existingPayment -> {
                    log.info("Duplicate idempotency key detected: {}. Returning existing payment: {}", 
                            request.getIdempotencyKey(), existingPayment.getId());
                    return paymentMapper.toDto(existingPayment);
                })
                .orElseGet(() -> processNewPayment(tenantId, userId, clientId, request));
    }

    private PaymentResponse processNewPayment(UUID tenantId, UUID userId, UUID clientId, PaymentRequest request) {
        // 2. Validation
        Account debtorAccount = validateRequest(tenantId, userId, clientId, request);

        // 3. Create Payment (Initial status: CREATED)
        Payment payment = new Payment();
        payment.setTenantId(tenantId);
        payment.setDebtorAccountId(request.getDebtorAccountId());
        payment.setCreditorAccountNumberMasked(request.getCreditorAccountNumberMasked());
        payment.setCreditorName(request.getCreditorName());
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency());
        payment.setStatus(PaymentStatus.CREATED);
        payment.setExternalReference(request.getExternalReference());
        payment.setIdempotencyKey(request.getIdempotencyKey());
        payment.setInitiatedAt(OffsetDateTime.now(ZoneOffset.UTC));

        Payment savedPayment = paymentRepository.save(payment);
        recordStatusHistory(savedPayment, PaymentStatus.CREATED, "Payment created");

        auditService.log(tenantId, "USER", userId.toString(), "PAYMENT_CREATE", 
                "PAYMENT", savedPayment.getId().toString(), null, request);

        // 4. Synchronous Execution
        return executePaymentSync(savedPayment, debtorAccount);
    }

    private PaymentResponse executePaymentSync(Payment payment, Account debtorAccount) {
        try {
            // Transition to VALIDATED
            updateStatus(payment, PaymentStatus.VALIDATED, "Payment validated");

            // Insufficient Balance Check & Deduction
            if (debtorAccount.getAvailableBalance().compareTo(payment.getAmount()) < 0) {
                throw new InsufficientBalanceException("Insufficient balance in debtor account");
            }

            debtorAccount.setAvailableBalance(debtorAccount.getAvailableBalance().subtract(payment.getAmount()));
            accountRepository.save(debtorAccount);

            // Transition to INITIATED
            updateStatus(payment, PaymentStatus.INITIATED, "Payment initiated and funds reserved");

            // Transition to PROCESSING
            updateStatus(payment, PaymentStatus.PROCESSING, "Payment processing");

            // Transition to SUCCESS
            payment.setCompletedAt(OffsetDateTime.now(ZoneOffset.UTC));
            updateStatus(payment, PaymentStatus.SUCCESS, "Payment completed successfully");
            metricsService.recordPaymentSuccess(payment.getTenantId());

        } catch (InsufficientBalanceException e) {
            log.warn("Payment failed due to insufficient balance: {}", payment.getId());
            payment.setFailureReason(e.getMessage());
            updateStatus(payment, PaymentStatus.FAILED, "Payment failed: " + e.getMessage());
            metricsService.recordPaymentFailure(payment.getTenantId(), "INSUFFICIENT_BALANCE");
        } catch (Exception e) {
            log.error("Payment execution failed for id: {}", payment.getId(), e);
            payment.setFailureReason(e.getMessage());
            updateStatus(payment, PaymentStatus.FAILED, "Payment failed: " + e.getMessage());
            metricsService.recordPaymentFailure(payment.getTenantId(), "SYSTEM_ERROR");
        }

        return paymentMapper.toDto(payment);
    }

    @Transactional
    public PaymentResponse cancelPayment(UUID tenantId, UUID paymentId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("payments.write");

        Payment payment = paymentRepository.findById(paymentId)
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));

        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            log.info("Payment {} is already cancelled", paymentId);
            return paymentMapper.toDto(payment);
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.FAILED) {
            throw new PaymentAlreadyProcessedException("Payment cannot be cancelled as it is already in status: " + payment.getStatus());
        }

        if (!isCancellable(payment.getStatus())) {
            throw new InvalidPaymentStateException("Payment cannot be cancelled in status: " + payment.getStatus());
        }

        PaymentStatus oldStatus = payment.getStatus();
        
        // If funds were deducted (INITIATED, PROCESSING), we should return them.
        // In this sync implementation, if it's in INITIATED or PROCESSING, funds were already deducted.
        if (oldStatus == PaymentStatus.INITIATED || oldStatus == PaymentStatus.PROCESSING) {
            Account debtorAccount = accountRepository.findById(payment.getDebtorAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("Debtor account not found during cancellation"));
            debtorAccount.setAvailableBalance(debtorAccount.getAvailableBalance().add(payment.getAmount()));
            accountRepository.save(debtorAccount);
            log.info("Refunded {} {} to account {} due to cancellation of payment {}", 
                    payment.getAmount(), payment.getCurrency(), payment.getDebtorAccountId(), payment.getId());
        }

        updateStatus(payment, PaymentStatus.CANCELLED, "Payment cancelled by user");

        auditService.log(tenantId, "SYSTEM", "SYSTEM", "PAYMENT_CANCEL", 
                "PAYMENT", paymentId.toString(), null, Map.of("oldStatus", oldStatus, "newStatus", PaymentStatus.CANCELLED));

        return paymentMapper.toDto(payment);
    }

    public PaymentResponse getPaymentById(UUID tenantId, UUID paymentId) {
        authorizationService.verifyTenant(tenantId);
        
        return paymentRepository.findById(paymentId)
                .filter(p -> p.getTenantId().equals(tenantId))
                .map(paymentMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + paymentId));
    }

    public List<PaymentResponse> getPayments(UUID tenantId, Specification<Payment> spec) {
        authorizationService.verifyTenant(tenantId);
        
        // Add tenant isolation to spec
        Specification<Payment> tenantSpec = (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
        return paymentRepository.findAll(Specification.where(tenantSpec).and(spec))
                .stream()
                .map(paymentMapper::toDto)
                .toList();
    }

    private Account validateRequest(UUID tenantId, UUID userId, UUID clientId, PaymentRequest request) {
        // Basic business validation
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Amount must be greater than zero");
        }

        if (!SUPPORTED_CURRENCIES.contains(request.getCurrency())) {
            throw new ValidationException("Unsupported currency: " + request.getCurrency());
        }

        // Debtor account validation
        Account debtorAccount = accountRepository.findByTenantIdAndId(tenantId, request.getDebtorAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Debtor account not found"));
        
        if (debtorAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new ValidationException("Debtor account is not active");
        }

        // Ownership check
        if (!debtorAccount.getUserCredentialId().equals(userId)) {
            throw new ValidationException("Debtor account does not belong to the user");
        }

        // Consent check
        if (clientId != null) {
            boolean hasConsent = consentService.validateConsent(tenantId, userId, clientId, "payments.write");
            if (!hasConsent) {
                throw new ValidationException("No active consent for payments.write");
            }
        }

        // Daily limit check
        BigDecimal dailyTotal = calculateDailyTotal(tenantId, userId);
        if (dailyTotal.add(request.getAmount()).compareTo(DAILY_LIMIT) > 0) {
            throw new ValidationException("Daily payment limit exceeded");
        }

        // Beneficiary format validation
        if (!request.getCreditorAccountNumberMasked().matches("^[A-Z0-9]{8,34}$")) {
            throw new ValidationException("Invalid creditor account number format");
        }

        return debtorAccount;
    }

    private BigDecimal calculateDailyTotal(UUID tenantId, UUID userId) {
        OffsetDateTime startOfDay = OffsetDateTime.now(ZoneOffset.UTC).toLocalDate().atStartOfDay().atOffset(ZoneOffset.UTC);
        return paymentRepository.findAllByTenantIdAndDebtorAccountIdAndStatusInAndCreatedAtAfter(
                tenantId, userId, List.of(PaymentStatus.SUCCESS, PaymentStatus.PROCESSING, PaymentStatus.INITIATED), startOfDay)
                .stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void updateStatus(Payment payment, PaymentStatus newStatus, String reason) {
        PaymentStatus oldStatus = payment.getStatus();
        payment.setStatus(newStatus);
        paymentRepository.save(payment);
        recordStatusHistory(payment, newStatus, reason);

        auditService.log(payment.getTenantId(), "SYSTEM", "SYSTEM", "PAYMENT_STATUS_CHANGE", 
                "PAYMENT", payment.getId().toString(), null, Map.of("oldStatus", oldStatus, "newStatus", newStatus, "reason", reason));
    }

    private void recordStatusHistory(Payment payment, PaymentStatus status, String reason) {
        PaymentStatusHistory history = new PaymentStatusHistory();
        history.setTenantId(payment.getTenantId());
        history.setPaymentId(payment.getId());
        history.setStatus(status);
        history.setChangedAt(OffsetDateTime.now(ZoneOffset.UTC));
        history.setReason(reason);
        history.setCreatedBy("system");
        history.setUpdatedBy("system");
        statusHistoryRepository.save(history);
    }

    private boolean isCancellable(PaymentStatus status) {
        return status == PaymentStatus.CREATED || status == PaymentStatus.VALIDATED || status == PaymentStatus.INITIATED;
    }
}
