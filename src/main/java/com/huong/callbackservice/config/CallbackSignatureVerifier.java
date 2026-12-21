package com.huong.callbackservice.config;

import com.huong.callbackservice.exception.InvalidCallbackHeaderException;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CallbackSignatureVerifier {
    private static final String ALGORITHM = "HmacSHA256";
    private final Map<String, byte[]> secretsByProvider;
    private final Duration tolerance;
    private final Clock clock;


    public CallbackSignatureVerifier(CallbackProperties props, Clock clock) {
        // props.secrets: map of provider -> secret, loaded from env vars, never from code
        this.secretsByProvider = props.secrets().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        e -> e.getValue().getBytes(StandardCharsets.UTF_8)));
        this.tolerance = props.timestampTolerance();
        this.clock = clock;
    }

    public boolean isValid(String provider, byte[] rawBody, String signatureHex, String timestamp) {
        long ts=parseTimestamp(timestamp);
        checkFresh(ts);
        byte[] secret = secretsByProvider.get(provider);
        if (secret == null || signatureHex == null) return false;

        byte[] provided;
        try {
            provided = HexFormat.of().parseHex(signatureHex.trim());
        } catch (IllegalArgumentException e) {
            return false; // not valid hex
        }
        return MessageDigest.isEqual(sign(secret, rawBody), provided); // constant-time
    }

    private void checkFresh(long ts) {
        Instant sent=Instant.ofEpochSecond(ts);
        Duration age=Duration.between(sent,clock.instant());
        // reject too old AND too far in the future (clock skew)
        if(age.compareTo(tolerance)>0 || age.negated().compareTo(tolerance)>0){
            throw new InvalidCallbackHeaderException("Timestamp outside allowed window");
        }
    }

    private long parseTimestamp(String timestamp) {
        try{
            return Long.parseLong(timestamp);
        }catch (NumberFormatException | NullPointerException ex){
            throw new InvalidCallbackHeaderException("Missing or invalid timestamp");
        }
    }

    public String sign(String provider, byte[] rawBody) { // handy for tests
        return HexFormat.of().formatHex(sign(secretsByProvider.get(provider), rawBody));
    }

    private byte[] sign(byte[] secret, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            return mac.doFinal(body);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

}
