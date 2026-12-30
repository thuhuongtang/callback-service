package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.*;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.repository.PaymentRepository;
import com.huong.callbackservice.repository.ProcessedCallbackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CallbackServiceTest {
    private static final String PROVIDER="growpay";
    @Mock
    PaymentRepository paymentRepository;
    @Mock
    ProcessedCallbackRepository processedCallbackRepository;
    @Mock
    ApplicationEventPublisher applicationEventPublisher;
    CallbackService callbackService;

    @BeforeEach
    void setUp(){
        callbackService=new CallbackService(paymentRepository, processedCallbackRepository, applicationEventPublisher);
    }

    private Payment pendingPayment() {
        return Payment.pending("u123", new BigDecimal("50.5"), "EUR", PaymentMethod.CARD,
                "i1123", "abc");
    }

    @Test
    void approvedCallbackMarksPaymentSuccessful(){
        Payment payment=pendingPayment();
        UUID paymentId = generatePaymentId();
        when (paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        CallbackResult result=callbackService.handle(PROVIDER,
                new CallbackRequest("evt-1",paymentId, CallbackOutcome.APPROVED));
        assertThat(result).isEqualTo(CallbackResult.APPLIED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(paymentRepository).save(payment);
        verify(processedCallbackRepository).save(any(ProcessedCallback.class));
    }

    private UUID generatePaymentId() {
        return UUID.fromString("82841c3c-aeaf-4d43-9ecc-22948bb936ea");
    }

    @Test
    void declinedCallbackMarksPaymentFailed(){
        Payment payment=pendingPayment();
        UUID paymentId = generatePaymentId();
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        CallbackResult result=callbackService.handle(PROVIDER,
                new CallbackRequest("evt-1",paymentId, CallbackOutcome.DECLINED));
        assertThat(result).isEqualTo(CallbackResult.APPLIED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        verify(paymentRepository).save(payment);
    }

    @Test
    void duplicateCallbackIsIgnored(){
        when(processedCallbackRepository.existsByProviderAndEventId(PROVIDER,"evt-1")).thenReturn(true);
        UUID paymentId = generatePaymentId();
        Payment payment=pendingPayment();
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        CallbackResult result=callbackService.handle(PROVIDER,
                new CallbackRequest("evt-1",paymentId,CallbackOutcome.APPROVED));
        assertThat(result).isEqualTo(CallbackResult.DUPLICATE);
        verify(paymentRepository,never()).save(any());
        verify(processedCallbackRepository,never()).save(any());
    }

    @Test
    void callbackForUnknownPaymentIsRejected(){
        UUID paymentId=generatePaymentId();
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.empty());
        assertThatThrownBy(()->callbackService.handle(PROVIDER,
                new CallbackRequest("evt-3",paymentId,CallbackOutcome.APPROVED)))
                .isInstanceOf(PaymentNotFoundException.class);
        verify(paymentRepository,never()).save(any());
    }
}
