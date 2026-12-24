package com.huong.callbackservice.controller;

import com.huong.callbackservice.config.CallbackSignatureVerifier;
import com.huong.callbackservice.config.SecurityConfig;
import com.huong.callbackservice.domain.CallbackOutcome;
import com.huong.callbackservice.domain.CallbackRequest;
import com.huong.callbackservice.domain.CallbackResult;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.service.CallbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CallbackController.class)
@Import(SecurityConfig.class)
public class CallbackControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CallbackService service;

    @MockitoBean
    CallbackSignatureVerifier verifier;

    private static final String GROW_PAY="grow-pay";
    private static final String SIGN="00".repeat(32);
    private static final String TS=Instant.now().plusSeconds(15).getEpochSecond() + "";

    @Autowired
    ObjectMapper mapper;

    @Test
    void returnAppliedOnValidCallback() throws Exception {
        CallbackRequest req = new CallbackRequest("event-1", UUID.randomUUID(), CallbackOutcome.APPROVED);
        String body = mapper.writeValueAsString(req);
        when(verifier.isValid("grow-pay", body.getBytes(StandardCharsets.UTF_8), SIGN, TS))
                .thenReturn(Boolean.TRUE);
        when(service.handle("grow-pay", new CallbackRequest("event-1", req.paymentId(),
                CallbackOutcome.APPROVED)))
                .thenReturn(CallbackResult.APPLIED);
        postCallback(GROW_PAY, SIGN, TS, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(CallbackResult.APPLIED.name()));
    }

    private ResultActions postCallback(String provider, String sign, String ts, String body) throws Exception {
        return mockMvc.perform(post("/callbacks/" + provider)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Signature", sign)
                .header("X-Timestamp", ts)
                .content(body));
    }

    @Test
    void returnDuplicateOnDuplicateCallback() throws Exception {
        CallbackRequest req = new CallbackRequest("event-1", UUID.randomUUID(), CallbackOutcome.APPROVED);
        String body= mapper.writeValueAsString(req);
        when(verifier.isValid("grow-pay", body.getBytes(StandardCharsets.UTF_8), SIGN, TS))
                .thenReturn(Boolean.TRUE);
        when(service.handle("grow-pay", new CallbackRequest("event-1", req.paymentId(),
                CallbackOutcome.APPROVED)))
                .thenReturn(CallbackResult.DUPLICATE);
        postCallback(GROW_PAY, SIGN, TS, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(CallbackResult.DUPLICATE.name()));
    }

    @Test
    void returnPaymentNotFoundOnInvalidPaymentId() throws Exception {
        CallbackRequest req = new CallbackRequest("event-1", UUID.randomUUID(), CallbackOutcome.APPROVED);
        String body = mapper.writeValueAsString(req);
        when(verifier.isValid("grow-pay", body.getBytes(StandardCharsets.UTF_8), SIGN, TS))
                .thenReturn(Boolean.TRUE);
        when(service.handle("grow-pay", req))
                .thenThrow(new PaymentNotFoundException(req.paymentId().toString()));
        postCallback(GROW_PAY, SIGN, TS, body)
                .andExpect(status().is(404))
                .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
    }

    @Test
    void return400OnInvalidBody() throws Exception {
        String body = """
                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                """.formatted("", "", "wrong-outcome");

        when(verifier.isValid("grow-pay", body.getBytes(StandardCharsets.UTF_8), SIGN, TS))
                .thenReturn(Boolean.TRUE);
        postCallback(GROW_PAY, SIGN, TS, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CALLBACK_PAYLOAD"));
    }

    @Test
    void return401OnBadSignature() throws Exception {
        CallbackRequest req = new CallbackRequest("event-1", UUID.randomUUID(), CallbackOutcome.APPROVED);

        postCallback("rapyd", SIGN, TS, mapper.writeValueAsString(req))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
