package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.Payment;
import com.huong.callbackservice.domain.PaymentMethod;
import com.huong.callbackservice.domain.PaymentResult;
import com.huong.callbackservice.dto.CreatePaymentRequest;
import com.huong.callbackservice.exception.IdempotencyConflictException;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {
    @Mock
    PaymentRepository paymentRepository;
    PaymentService paymentService;
    private static final String HASH = "c087f5ada3c2f009a11e15d1412db748f38e0596706d67479fc6b1a02a7133ff";

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository);
    }

    private Payment pendingPayment() {
        return Payment.pending("u123", new BigDecimal("50.5"), "EUR", PaymentMethod.CARD,
                "i1123", HASH);
    }

    @Test
    void sameKeyWithDifferentAmountIsRejected() {
        Payment existing = pendingPayment();
        when(paymentRepository.findByUserIdAndIdempotencyKey(existing.getUserId(), "key-123"))
                .thenReturn(Optional.of(existing));
        CreatePaymentRequest changedRequest = new CreatePaymentRequest(new BigDecimal("10"),
                "EUR", PaymentMethod.CARD);
        assertThatThrownBy(() -> paymentService.create("key-123", "u123", changedRequest))
                .isInstanceOf(IdempotencyConflictException.class);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void sameKeyWithSameRequestBodyIsReturned() {
        Payment existing = pendingPayment();
        when(paymentRepository.findByUserIdAndIdempotencyKey(existing.getUserId(), "i1123"))
                .thenReturn(Optional.of(existing));
        CreatePaymentRequest request = new CreatePaymentRequest(new BigDecimal("50.5"),
                "EUR", PaymentMethod.CARD);
        PaymentResult result = paymentService.create("i1123", "u123", request);
        assertThat(result.created()).isFalse();
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void getValidPaymentId() {
        Payment existing = pendingPayment();
        UUID id = UUID.randomUUID();
        ReflectionTestUtils.setField(existing, "id", id);
        when(paymentRepository.findById(id)).thenReturn(Optional.of(existing));
        Payment found = paymentService.get(id, existing.getUserId());
        assertThat(found.getId()).isEqualTo(id);
    }

    @Test
    void getInvalidPaymentId() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenThrow(new PaymentNotFoundException(id.toString()));
        assertThatThrownBy(() -> paymentService.get(id, "user-1"))
                .isInstanceOf(PaymentNotFoundException.class);
    }

    @Test
    void concurrentDuplicateReturnsWinner() {
        Payment payment = mock(Payment.class);
        when(payment.getRequestHash()).thenReturn(HASH);
        when(paymentRepository.findByUserIdAndIdempotencyKey("u123", "key-123"))
                .thenReturn(Optional.empty()) // first lookup
                .thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenThrow(new DataIntegrityViolationException("duplicate key"));
        CreatePaymentRequest request = new CreatePaymentRequest(new BigDecimal("50.5"),
                "EUR", PaymentMethod.CARD);
        PaymentResult result = paymentService.create("key-123", "u123", request);
        assertThat(result.created()).isFalse();
        assertThat(result.payment()).isSameAs(payment);
    }

    @Test
    void paymentIsPersistedSuccessfully() {
        when(paymentRepository.findByUserIdAndIdempotencyKey("u123", "key-123")).thenReturn(Optional.empty());
        Payment pending = mock(Payment.class);
        UUID id = UUID.randomUUID();
        when(pending.getId()).thenReturn(id);
        when(paymentRepository.save(any(Payment.class))).thenReturn(pending);
        CreatePaymentRequest request = new CreatePaymentRequest(new BigDecimal("50.5"),
                "EUR", PaymentMethod.CARD);
        PaymentResult result = paymentService.create("key-123", "u123", request);
        assertThat(result.created()).isTrue();
        assertThat(result.payment().getId()).isEqualTo(id);
    }
}
