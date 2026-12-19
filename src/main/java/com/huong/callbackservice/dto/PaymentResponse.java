package com.huong.callbackservice.dto;

import com.huong.callbackservice.domain.Payment;
import com.huong.callbackservice.domain.PaymentMethod;
import com.huong.callbackservice.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id, String userId, BigDecimal amount,
        String currency, PaymentMethod paymentMethod, PaymentStatus status,
        Instant createdAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getUserId(), p.getAmount(),
                p.getCurrency(),
                p.getPaymentMethod(), p.getStatus(), p.getCreatedAt());
    }
}
