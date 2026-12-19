package com.huong.callbackservice.domain;

public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    EXPIRED;

    public boolean canTransitionTo(PaymentStatus to) {
        return switch (this) {
            case PENDING -> to == SUCCESS || to == FAILED || to == EXPIRED;
            case FAILED -> to == SUCCESS;
            case SUCCESS, EXPIRED -> false;
        };
    }
}
