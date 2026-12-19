package com.huong.callbackservice.controller;

import com.huong.callbackservice.domain.CallbackOutcome;
import com.huong.callbackservice.domain.CallbackRequest;
import com.huong.callbackservice.domain.CallbackResult;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.service.CallbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CallbackController.class)
public class CallbackControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CallbackService service;

    @Test
    void returnAppliedOnValidCallback() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(service.handle("grow-pay", new CallbackRequest("event-1", paymentId,
                CallbackOutcome.APPROVED)))
                .thenReturn(CallbackResult.APPLIED);
        mockMvc.perform(post("/callbacks/grow-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                                """.formatted("event-1", paymentId, CallbackOutcome.APPROVED)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(CallbackResult.APPLIED.name()));
    }

    @Test
    void returnDuplicateOnDuplicateCallback() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(service.handle("grow-pay", new CallbackRequest("event-1", paymentId,
                CallbackOutcome.APPROVED)))
                .thenReturn(CallbackResult.DUPLICATE);
        mockMvc.perform(post("/callbacks/grow-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                                """.formatted("event-1", paymentId, CallbackOutcome.APPROVED)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(CallbackResult.DUPLICATE.name()));
    }

    @Test
    void returnPaymentNotFoundOnInvalidPaymentId() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(service.handle("grow-pay", new CallbackRequest("event-1", paymentId,
                CallbackOutcome.APPROVED)))
                .thenThrow(new PaymentNotFoundException(paymentId.toString()));
        mockMvc.perform(post("/callbacks/grow-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                                """.formatted("event-1", paymentId, CallbackOutcome.APPROVED)))
                .andExpect(status().is(404))
                .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
    }

    @Test
    void return400OnInvalidBody() throws Exception {
        mockMvc.perform(post("/callbacks/grow-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                                """.formatted("", "", CallbackOutcome.APPROVED)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("eventId")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("paymentId")));
    }

    @Test
    void return400OnMalformedJson() throws Exception {
        mockMvc.perform(post("/callbacks/grow-pay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"%s", "paymentId":"%s", "outcome":"%s"}
                                """.formatted("event-1", "wrong-id", "wrong-outcome")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }
}
