package com.huong.callbackservice.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CallbackRequest(
        @NotBlank String eventId,
        @NotNull UUID paymentId,
        @NotNull CallbackOutcome outcome) {
}
