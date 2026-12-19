package com.huong.callbackservice.domain;

import com.huong.callbackservice.exception.InvalidStatusTransitionException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

public class PaymentTest {
    @Test
    void successfulPaymentCannotBecomeFailed(){
        Payment payment = pendingPayment();
        payment.transitionTo(PaymentStatus.SUCCESS);
        Assertions.assertThatThrownBy(() -> payment.transitionTo(PaymentStatus.FAILED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("SUCCESS -> FAILED");
    }

    private Payment pendingPayment() {
        return Payment.pending("u123", new BigDecimal("50.5"), "EUR", PaymentMethod.CARD,
                "i1123", "abc");
    }

    @Test
    void failedPaymentCanSucceedOnceOnLateCallback(){
        Payment payment = pendingPayment();
        payment.transitionTo(PaymentStatus.FAILED);
        payment.transitionTo(PaymentStatus.SUCCESS);
        Assertions.assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void paymentCannotFailAgainAfterLateSuccess(){
        Payment payment = pendingPayment();
        payment.transitionTo(PaymentStatus.FAILED);
        payment.transitionTo(PaymentStatus.SUCCESS);
        Assertions.assertThatThrownBy(() -> payment.transitionTo(PaymentStatus.FAILED))
                .isInstanceOf(InvalidStatusTransitionException.class);
        Assertions.assertThat(payment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }
}
