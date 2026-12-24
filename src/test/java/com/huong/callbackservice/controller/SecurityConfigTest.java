package com.huong.callbackservice.controller;

import com.huong.callbackservice.config.SecurityConfig;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigTest.StubController.class)
@Import({SecurityConfig.class, SecurityConfigTest.StubController.class})
public class SecurityConfigTest {
    @RestController
    static class StubController {
        @PostMapping("/payments")
        String create() {
            return "ok";
        }
    }

    @Autowired
    MockMvc mvc;

    private static final String ISSUER = "https://auth.test";
    private static final String AUDIENCE = "callback-service";
    private static final KeyPair KEY = newKeyPair();
    private static final KeyPair OTHER_KEY = newKeyPair();

    private static KeyPair newKeyPair() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }


    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) throws IOException {
        Path pem = Files.createTempFile("jwt-public", ".pem");
        Files.writeString(pem, "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(KEY.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n");
        registry.add("app.jwt.public-key", () -> pem.toUri().toString());
        registry.add("app.jwt.issuer", () -> ISSUER);
        registry.add("app.jwt.audience", () -> AUDIENCE);

    }

    @Test
    void acceptsValidToken() throws Exception {
        send(token(KEY, claims()), 200);
    }

    @Test
    void rejectsMissingToken() throws Exception {
        mvc.perform(post("/payments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongSignature() throws Exception {
        send(token(OTHER_KEY, claims()), 401);
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        send(token(KEY, claims().issuer("https://evil.test")), 401);
    }

    @Test
    void rejectsWrongAudience() throws Exception {
        send(token(KEY, claims().audience("other-service")), 401);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        // beyond the default 60 s clock skew
        send(token(KEY, claims().expirationTime(Date.from(Instant.now().minusSeconds(120)))), 401);
    }

    @Test
    void rejectsTokenWithoutExpiry() throws Exception {
        send(token(KEY, claims().expirationTime(null)), 401);
    }

    private void send(String token, int expected) throws Exception {
        mvc.perform(post("/payments").header("Authorization", "Bearer " + token))
                .andExpect(status().is(expected));
    }

    private static JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder()
                .subject("user-1")
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .expirationTime(Date.from(Instant.now().plusSeconds(300)));
    }

    private static String token(KeyPair key, JWTClaimsSet.Builder claims) throws Exception {
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
        jwt.sign(new RSASSASigner(key.getPrivate()));
        return jwt.serialize();
    }

}
