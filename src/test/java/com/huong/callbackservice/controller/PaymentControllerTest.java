package com.huong.callbackservice.controller;

import com.huong.callbackservice.config.SecurityConfig;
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
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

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
@Import(SecurityConfig.class)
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

            given(paymentService.create(anyString(), eq(payment.getUserId()), any()))
                    .willReturn(result);
            postPayments(idempotencyKey, payment.getUserId(), VALID_BODY)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.status").value(PaymentStatus.PENDING.name()));
        }

        private ResultActions postPayments(String idempotencyKey, String owner,
                                                    String body) throws Exception {
            var request = post("/payments")
                    .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(owner)))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body);
            if(idempotencyKey != null) {
                request.header("Idempotency-Key", idempotencyKey);
            }
            return mockMvc.perform(request);
        }

        @Test
        void returns200_whenRequestIsExisted() throws Exception{
            String idempotencyKey = "key-123";
            Payment payment = Payment.pending("u-1001", new BigDecimal("25.50"),
                    "USD", PaymentMethod.CARD, idempotencyKey, "xyz");
            UUID id=UUID.randomUUID();
            ReflectionTestUtils.setField(payment,"id",id);
            PaymentResult result = new PaymentResult(payment, false);
            given(paymentService.create(anyString(), eq(payment.getUserId()), any()))
                    .willReturn(result);
            postPayments(idempotencyKey, payment.getUserId(), VALID_BODY)
                    .andExpect(status().is(200))
                    .andExpect(header().doesNotExist("Location"));
        }

        @Test
        void returns400_whenIdempotencyKeyIsMissing() throws Exception {
            postPayments(null, "user-1", VALID_BODY)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists());
            then(paymentService).should(never()).create(anyString(), eq("user-1"), any());
        }

        @Test
        void returns400_withFieldErrors_whenBodyIsInvalid() throws Exception {
            String invalidBody= """
                    {"userId":"","amount":-25.50,"currency":"UD","paymentMethod":"CARD"}
                    """;
            postPayments("key-123", "user-1", invalidBody)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("amount")))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("currency")));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void returns400_whenJsonMalformed() throws Exception {
            String invalidBody= """
                    {"userId":"u123","amount":25.50,"currency":"USD","paymentMethod":"INVALID"}
                    """;
            postPayments("key-123", "u123", invalidBody)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void returns409_whenIdempotencyKeySameButRequestChanged() throws Exception{
            when(paymentService.create(eq("key-123"), eq("user-1"), any()))
                    .thenThrow(IdempotencyConflictException.class);
            postPayments("key-123", "user-1", VALID_BODY)
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        }

        @Test
        void returns400_longIdempotencyKey() throws Exception{
            postPayments("a".repeat(65), "user-1", VALID_BODY)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"));
        }

        @Test
        void return400_emptyBody() throws Exception{
            postPayments("key-123", "user-1", "{}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("amount")));
        }
    }

    @Nested
    class GetPayment {
        private ResultActions getPayment(String paymentId, String owner) throws Exception {
            var request = get("/payments/" + paymentId)
                    .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(owner)));

            return mockMvc.perform(request);
        }

        @Test
        void returns200_whenPaymentExists() throws Exception {
            UUID id = UUID.randomUUID();
            Payment payment = Payment.pending("u-1001", new BigDecimal("25.50"),
                    "USD", PaymentMethod.CARD, "key-123", "xyz");
            ReflectionTestUtils.setField(payment, "id", id);
            given(paymentService.get(id, payment.getUserId())).willReturn(payment);
            getPayment(id.toString(), payment.getUserId())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()));
        }

        @Test
        void returns400_whenIdNotUuid() throws Exception{
            getPayment("not-a-uuid", "user-1")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_ID"));
            then(paymentService).shouldHaveNoInteractions();
        }

        @Test
        void return404_whenPaymentNotFound() throws Exception {
            UUID id = UUID.randomUUID();
            String owner = "user-1";
            given(paymentService.get(id, owner)).willThrow(new PaymentNotFoundException(id.toString()));
            getPayment(id.toString(), owner)
                    .andExpect(status().is(404))
                    .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"));
        }
    }
}
