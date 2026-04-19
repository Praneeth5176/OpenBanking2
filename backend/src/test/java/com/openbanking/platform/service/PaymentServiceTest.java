package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.openbanking.platform.dto.payment.PaymentRequest;
import com.openbanking.platform.dto.payment.PaymentResponse;
import com.openbanking.platform.entity.Account;
import com.openbanking.platform.entity.Payment;
import com.openbanking.platform.entity.enums.AccountStatus;
import com.openbanking.platform.entity.enums.PaymentStatus;
import com.openbanking.platform.exception.InsufficientBalanceException;
import com.openbanking.platform.exception.InvalidPaymentStateException;
import com.openbanking.platform.exception.PaymentAlreadyProcessedException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.security.AuthorizationService;
import com.openbanking.platform.service.AuditService;
import com.openbanking.platform.service.ConsentService;
import com.openbanking.platform.service.PaymentService;
import com.openbanking.platform.mapper.PaymentMapper;
import com.openbanking.platform.repository.AccountRepository;
import com.openbanking.platform.repository.PaymentRepository;
import com.openbanking.platform.repository.PaymentStatusHistoryRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private PaymentStatusHistoryRepository statusHistoryRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private ConsentService consentService;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private AuditService auditService;
    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private PaymentService paymentService;

    private UUID tenantId;
    private UUID userId;
    private PaymentRequest paymentRequest;
    private Account account;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        paymentRequest = new PaymentRequest();
        paymentRequest.setDebtorAccountId(UUID.randomUUID());
        paymentRequest.setAmount(new BigDecimal("100.00"));
        paymentRequest.setCurrency("USD");
        paymentRequest.setCreditorAccountNumberMasked("ABC12345678");
        paymentRequest.setCreditorName("John Doe");
        paymentRequest.setIdempotencyKey("unique-key-123");

        account = new Account();
        account.setId(paymentRequest.getDebtorAccountId());
        account.setTenantId(tenantId);
        account.setUserCredentialId(userId);
        account.setStatus(AccountStatus.ACTIVE);
        account.setAvailableBalance(new BigDecimal("1000.00"));
    }

    @Test
    void createPayment_ShouldReturnExisting_WhenIdempotencyKeyExists() {
        Payment existingPayment = new Payment();
        when(paymentRepository.findByTenantIdAndIdempotencyKey(tenantId, "unique-key-123"))
                .thenReturn(Optional.of(existingPayment));
        when(paymentMapper.toDto(existingPayment)).thenReturn(new PaymentResponse());

        PaymentResponse response = paymentService.createPayment(tenantId, userId, null, paymentRequest);

        assertNotNull(response);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_ShouldSucceed_WhenValid() {
        when(paymentRepository.findByTenantIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(accountRepository.findByTenantIdAndId(tenantId, paymentRequest.getDebtorAccountId()))
                .thenReturn(Optional.of(account));
        when(paymentRepository.findAllByTenantIdAndDebtorAccountIdAndStatusInAndCreatedAtAfter(any(), any(), any(), any()))
                .thenReturn(java.util.List.of());
        when(paymentRepository.save(any())).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            return p;
        });
        when(paymentMapper.toDto(any())).thenReturn(new PaymentResponse());

        PaymentResponse response = paymentService.createPayment(tenantId, userId, null, paymentRequest);

        assertNotNull(response);
        verify(paymentRepository, atLeastOnce()).save(any());
        verify(statusHistoryRepository, atLeast(5)).save(any());
        assertEquals(new BigDecimal("900.00"), account.getAvailableBalance());
    }

    @Test
    void createPayment_ShouldFail_WhenInsufficientBalance() {
        account.setAvailableBalance(new BigDecimal("50.00"));
        when(paymentRepository.findByTenantIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(accountRepository.findByTenantIdAndId(tenantId, paymentRequest.getDebtorAccountId()))
                .thenReturn(Optional.of(account));
        when(paymentRepository.findAllByTenantIdAndDebtorAccountIdAndStatusInAndCreatedAtAfter(any(), any(), any(), any()))
                .thenReturn(java.util.List.of());
        when(paymentRepository.save(any())).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            return p;
        });
        when(paymentMapper.toDto(any())).thenReturn(new PaymentResponse());

        PaymentResponse response = paymentService.createPayment(tenantId, userId, null, paymentRequest);

        assertNotNull(response);
        verify(statusHistoryRepository, atLeast(2)).save(any()); // CREATED, VALIDATED, then FAILED
        // The last history would be FAILED.
        verify(statusHistoryRepository).save(argThat(h -> h.getStatus() == PaymentStatus.FAILED));
        assertEquals(new BigDecimal("50.00"), account.getAvailableBalance()); // Not deducted
    }

    @Test
    void cancelPayment_ShouldRefund_WhenInInitiatedStatus() {
        Payment payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setTenantId(tenantId);
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setAmount(new BigDecimal("100.00"));
        payment.setDebtorAccountId(account.getId());
        
        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));
        when(accountRepository.findById(payment.getDebtorAccountId())).thenReturn(Optional.of(account));
        when(paymentMapper.toDto(any())).thenReturn(new PaymentResponse());

        paymentService.cancelPayment(tenantId, payment.getId());

        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());
        assertEquals(new BigDecimal("1100.00"), account.getAvailableBalance());
    }

    @Test
    void cancelPayment_ShouldThrowAlreadyProcessed_WhenInSuccessStatus() {
        Payment payment = new Payment();
        payment.setTenantId(tenantId);
        payment.setStatus(PaymentStatus.SUCCESS);
        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));

        assertThrows(PaymentAlreadyProcessedException.class, () -> paymentService.cancelPayment(tenantId, UUID.randomUUID()));
    }

    @Test
    void createPayment_ShouldThrowValidation_WhenAmountIsZero() {
        paymentRequest.setAmount(BigDecimal.ZERO);

        assertThrows(ValidationException.class, () -> paymentService.createPayment(tenantId, userId, null, paymentRequest));
    }

    @Test
    void createPayment_ShouldThrowValidation_WhenAccountNotActive() {
        account.setStatus(AccountStatus.INACTIVE);
        when(paymentRepository.findByTenantIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(accountRepository.findByTenantIdAndId(tenantId, paymentRequest.getDebtorAccountId()))
                .thenReturn(Optional.of(account));

        assertThrows(ValidationException.class, () -> paymentService.createPayment(tenantId, userId, null, paymentRequest));
    }

    @Test
    void cancelPayment_ShouldSucceed_WhenCancellable() {
        Payment payment = new Payment();
        payment.setId(UUID.randomUUID());
        payment.setTenantId(tenantId);
        payment.setStatus(PaymentStatus.CREATED);
        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));
        when(paymentMapper.toDto(any())).thenReturn(new PaymentResponse());

        PaymentResponse response = paymentService.cancelPayment(tenantId, UUID.randomUUID());

        assertNotNull(response);
        assertEquals(PaymentStatus.CANCELLED, payment.getStatus());
    }

    @Test
    void cancelPayment_ShouldThrowInvalidState_WhenInFailedStatus() {
        Payment payment = new Payment();
        payment.setTenantId(tenantId);
        payment.setStatus(PaymentStatus.FAILED);
        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));

        assertThrows(PaymentAlreadyProcessedException.class, () -> paymentService.cancelPayment(tenantId, UUID.randomUUID()));
    }
}
