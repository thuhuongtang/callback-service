package com.huong.callbackservice.controller;

import com.huong.callbackservice.domain.Payment;
import com.huong.callbackservice.domain.PaymentMethod;
import com.huong.callbackservice.domain.PaymentResult;
import com.huong.callbackservice.domain.PaymentStatus;
import com.huong.callbackservice.exception.IdempotencyConflictException;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.service.PaymentService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.UUID;


/**
 * Web-layer slice test: loads only the controller, @RestControllerAdvice,
 * validation and JSON conversion. No database, no real service.
 *
 * ADAPT: service method names, response DTO, and the error-body field names
 * ("status", "message", "errors[].field") to match your GlobalExceptionHandler.
 */
@WebMvcTest(PaymentController.class)
public class PaymentControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PaymentService paymentService;

    private final String VALID_BODY="""
                    {"userId":"u-1001","amount":25.50,"currency":"USD","paymentMethod":"CARD"}
                    """;

    @Nested
    class CreatePayment {

        @Test
        void returns201_whenRequestIsValid() throws Exception {
            String idempotencyKey = "key-123";
            Payment payment = Payment.pending("u-1001", new BigDecimal("25.50"),
                    "USD", PaymentMethod.CARD, idempotencyKey, "xyz");
            UUID id=UUID.randomUUID();
            ReflectionTestUtils.setField(payment,"id",id);
            PaymentResult result = new PaymentResult(payment, true);

            given(paymentService.create(anyString(), any()))
                    .willReturn(result);
            mockMvc.perform(post("/payments")
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.status").value(PaymentStatus.PENDING.name()));
        }

        @Test
        void returns200_whenRequestIsExisted() throws Exception{
            String idempotencyKey = "key-123";
            Payment payment = Payment.pending("u-1001", new BigDecimal("25.50"),
                    "USD", PaymentMethod.CARD, idempotencyKey, "xyz");
            UUID id=UUID.randomUUID();
            ReflectionTestUtils.setField(payment,"id",id);
            PaymentResult result = new PaymentResult(payment, false);
            given(paymentService.create(anyString(), any()))
                    .willReturn(result);
            mockMvc.perform(post("/payments")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(VALID_BODY))
                    .andExpect(status().is(200))
                    .andExpect(header().doesNotExist("Location"));
        }

        @Test
        void returns400_whenIdempotencyKeyIsMissing() throws Exception {
            mockMvc.perform(post("/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(VALID_BODY))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists());
            then(paymentService).should(never()).create(anyString(), any());
        }

        @Test
        void returns400_withFieldErrors_whenBodyIsInvalid() throws Exception {
            String invalidBody= """
                    {"userId":"","amount":-25.50,"currency":"UD","paymentMethod":"CARD"}
                    """;
            mockMvc.perform(post("/payments")
                    .header("Idempotency-Key", "key-123")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidBody))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("userId")))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("amount")))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("currency")));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void returns400_whenJsonMalformed() throws Exception {
            String invalidBody= """
                    {"userId":"u123","amount":25.50,"currency":"USD","paymentMethod":"INVALID"}
                    """;
            mockMvc.perform(post("/payments")
                            .header("Idempotency-Key", "key-123")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidBody))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void returns409_whenIdempotencyKeySameButRequestChanged() throws Exception{
            when(paymentService.create(eq("key-123"), any()))
                    .thenThrow(IdempotencyConflictException.class);
            mockMvc.perform(post("/payments")
                    .header("Idempotency-Key", "key-123")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(VALID_BODY))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        }

        @Test
        void returns400_longIdempotencyKey() throws Exception{
            mockMvc.perform(post("/payments")
                    .header("Idempotency-Key", "a".repeat(65))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(VALID_BODY))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"));
        }

        @Test
        void return400_emptyBody() throws Exception{
            mockMvc.perform(post("/payments")
                    .header("Idempotency-Key", "key-123")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("userId")));
        }
    }

    @Nested
    class GetPayment {
        @Test
        void returns200_whenPaymentExists() throws Exception{
            UUID id=UUID.randomUUID();
            Payment payment = Payment.pending("u-1001", new BigDecimal("25.50"),
                    "USD", PaymentMethod.CARD, "key-123", "xyz");
            ReflectionTestUtils.setField(payment,"id", id);
            given(paymentService.get(id)).willReturn(payment);
            mockMvc.perform(get("/payments/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()));
        }

        @Test
        void returns400_whenIdNotUuid() throws Exception{
            mockMvc.perform(get("/payments/{id}","not-a-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_ID"));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void return404_whenPaymentNotFound() throws Exception{
            UUID id=UUID.randomUUID();
            given(paymentService.get(id)).willThrow(new PaymentNotFoundException(id.toString()));
            mockMvc.perform(get("/payments/{id}", id))
                    .andExpect(status().is(404))
                    .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
        }
    }
}
