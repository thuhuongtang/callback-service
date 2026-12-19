package com.huong.callbackservice.exception;

import com.huong.callbackservice.domain.PaymentStatus;

public class InvalidStatusTransitionException extends RuntimeException{
    public InvalidStatusTransitionException(PaymentStatus from, PaymentStatus to) {
        super("Invalid status transition: " + from + " -> " + to);
    }
}
