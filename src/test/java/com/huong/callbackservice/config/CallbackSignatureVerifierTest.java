package com.huong.callbackservice.config;

import com.huong.callbackservice.exception.InvalidCallbackHeaderException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

public class CallbackSignatureVerifierTest {
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final CallbackSignatureVerifier verifier = new CallbackSignatureVerifier(
            new CallbackProperties(Map.of("rapyd", "test-secret"), Duration.ofMinutes(5)), clock);
    private final byte[] body = """
            {"id":"p1","status":"SUCCESS"}
            """.getBytes(StandardCharsets.UTF_8);

    @Test
    void acceptValidSign() {
        Instant ts = NOW.plus(4, ChronoUnit.MINUTES);
        String sign = verifier.sign("rapyd", body);
        assertThat(verifier.isValid("rapyd", body, sign, String.valueOf(ts.getEpochSecond())))
                .isTrue();
    }

    @Test
    void rejectInvalidSign() {
        String badSign = "00".repeat(32);
        Instant ts = NOW.plus(4, ChronoUnit.MINUTES);
        assertThat(verifier.isValid("rapyd", body, badSign, String.valueOf(ts.getEpochSecond())))
                .isFalse();
    }

    @Test
    void rejectTemperedBody() {
        String sign = verifier.sign("rapyd", body);
        byte[] temperedBody = """
                {"id":"p1","status":"FAILED"}
                """.getBytes(StandardCharsets.UTF_8);
        Instant ts = NOW.plus(4, ChronoUnit.MINUTES);
        assertThat(verifier.isValid("rapyd", temperedBody, sign, String.valueOf(ts.getEpochSecond())))
                .isFalse();
    }

    @Test
    void rejectMissingMalformedOrUnknownProvider() {
        String tsStr = String.valueOf(NOW.plus(4, ChronoUnit.MINUTES).getEpochSecond());
        assertThat(verifier.isValid("unknown", body, "a-sign", tsStr)).isFalse();
        assertThat(verifier.isValid("rapyd", body, null, tsStr)).isFalse();
        assertThat(verifier.isValid("rapyd", body, "not-a-hex", tsStr)).isFalse();
    }

    @Test
    void acceptFreshTimestamp() {
        assertThatCode(() -> verifier.isValid(
                "rapyd", body, "00".repeat(32), "" + NOW.getEpochSecond()))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectTimestampOlderThanTolerance(){
        long ts = NOW.minusSeconds(301).getEpochSecond();
        assertThatThrownBy(()->verifier.isValid("rapyd", body, "00".repeat(32), ""+ts))
                .isInstanceOf(InvalidCallbackHeaderException.class);
    }

    @Test
    void rejectTimestampTooFarInTheFuture(){
        long ts=NOW.plusSeconds(301).getEpochSecond();
        assertThatThrownBy(()->verifier.isValid("rapyd", body, "00".repeat(32), ""+ts))
                .isInstanceOf(InvalidCallbackHeaderException.class);
    }

    @Test
    void rejectTimestampNullOrNotANumber(){
        assertThatThrownBy(()-> verifier.isValid("rapyd", body, "00".repeat(32), null))
                .isInstanceOf(InvalidCallbackHeaderException.class);
        assertThatThrownBy(()-> verifier.isValid("rapyd", body, "00".repeat(32), "not-a-number"))
                .isInstanceOf(InvalidCallbackHeaderException.class);
    }
}
