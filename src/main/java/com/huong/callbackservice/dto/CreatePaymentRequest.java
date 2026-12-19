package com.huong.callbackservice.dto;

import com.huong.callbackservice.domain.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotBlank
        @Size(max = 64)
        String userId,

        @NotNull
        @DecimalMin(value = "0.00", message = "must be greater than zero")
        @Digits(integer = 15,fraction = 4)
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter uppercase ISO code, e.g. USD")
        String currency,

        @NotNull
        PaymentMethod paymentMethod
) {
}
