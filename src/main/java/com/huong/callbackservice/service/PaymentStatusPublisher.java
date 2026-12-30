package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.PaymentStatusChanged;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty("app.sqs.queue-url")
class PaymentStatusPublisher {
    private static final Logger log = LoggerFactory.getLogger(PaymentStatusPublisher.class);

    private final SqsClient sqs;
    private final JsonMapper json; // tools.jackson.databind.json.JsonMapper
    private final String queueUrl;

    PaymentStatusPublisher(SqsClient sqs, JsonMapper json,
                           @Value("${app.sqs.queue-url}") String queueUrl) {
        this.sqs = sqs;
        this.json = json;
        this.queueUrl = queueUrl;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(PaymentStatusChanged event) {
        try {
            sqs.sendMessage(r -> r.queueUrl(queueUrl)
                    .messageBody(json.writeValueAsString(event)));
        } catch (RuntimeException e) {
            log.error("Publish failed for payment {}", event.paymentId(), e);
        }
    }
}
