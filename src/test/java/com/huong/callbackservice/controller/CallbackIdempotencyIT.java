package com.huong.callbackservice.controller;

import com.huong.callbackservice.config.CallbackSignatureVerifier;
import com.huong.callbackservice.domain.CallbackOutcome;
import com.huong.callbackservice.domain.CallbackResult;
import com.jayway.jsonpath.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
public class CallbackIdempotencyIT {
    private static final Logger log = LoggerFactory.getLogger(CallbackIdempotencyIT.class);
    @Container
    @ServiceConnection
    static MySQLContainer mysql=new MySQLContainer("mysql:8.4");

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    CallbackSignatureVerifier verifier;

    @BeforeEach
    void cleanUp(){
        jdbcTemplate.execute("delete from processed_callback");
        jdbcTemplate.execute("delete from payments");
    }

    @Test
    void sameCallbackTwice_updatesOnce_andReturnsSameResponse() throws Exception {
        String paymentId = createPayment("key-123");
        log.info("Payment Id: {}", paymentId);
        String callback = """
                {"eventId":"%s","paymentId":"%s","outcome":"%s"}
                """.formatted("event-1", paymentId, CallbackOutcome.APPROVED);
        String sign = verifier.sign("grow-pay", callback.getBytes(StandardCharsets.UTF_8));
        String ts = Instant.now().plusSeconds(15).getEpochSecond() + "";
        String first = postCallback(callback, sign, ts)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String second = postCallback(callback, sign, ts)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        CallbackResult secondResult = mapper.readValue(second, CallbackResult.class);

        // same response
        assertThat(secondResult).isEqualTo(CallbackResult.DUPLICATE);

        // one update only
        Integer events = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM processed_callback WHERE event_id = ? and provider = ?", Integer.class,
                "event-1", "grow-pay");
        assertThat(events).isEqualTo(1);

        mvc.perform(get("/payments/{id}", paymentId)
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject("u123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    private ResultActions postCallback(String callback, String sign, String ts) throws Exception {
        return mvc.perform(post("/callbacks/grow-pay")
                .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject("u123")))
                .contentType(APPLICATION_JSON).content(callback)
                .header("X-Signature", sign)
                .header("X-Timestamp", ts));
    }

    private String createPayment(String idempotencyKey) throws Exception {
        String body = mvc.perform(post("/payments")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject("u123")))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(APPLICATION_JSON)
                        .content("""
                            {"userId":"u123","amount":"100.00","currency":"USD","paymentMethod":"CARD"}
                            """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id").toString();
    }

}
