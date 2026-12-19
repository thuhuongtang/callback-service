package com.huong.callbackservice.domain;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

public class PaymentStatusTest {
    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "PENDING, SUCCESS",
            "PENDING, FAILED",
            "PENDING, EXPIRED",
            "FAILED, SUCCESS"
    })
    void allowsValidTransitions(PaymentStatus from, PaymentStatus to) {
        Assertions.assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is rejected")
    @CsvSource({
            "PENDING, PENDING",
            "SUCCESS, FAILED",
            "SUCCESS, PENDING",
            "FAILED, PENDING",
            "FAILED, EXPIRED",
            "EXPIRED, PENDING",
            "EXPIRED, SUCCESS"
    })
    void rejectsInvalidTransitions(PaymentStatus from, PaymentStatus to) {
        Assertions.assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest(name = "SUCCESS -> {0} is rejected")
    @EnumSource(PaymentStatus.class)
    void successIsFinal(PaymentStatus target){
        Assertions.assertThat(PaymentStatus.SUCCESS.canTransitionTo(target)).isFalse();
    }
}
