package com.huong.callbackservice.domain;

import java.time.Instant;
import java.util.UUID;

public record PaymentStatusChanged(UUID paymentId, String oldStatus, String newStatus, Instant occurredAt) {
}
