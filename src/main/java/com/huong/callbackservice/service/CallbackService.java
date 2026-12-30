package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.*;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.repository.PaymentRepository;
import com.huong.callbackservice.repository.ProcessedCallbackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class CallbackService {
    private static final Logger log = LoggerFactory.getLogger(CallbackService.class);
    private final PaymentRepository paymentRepository;
    private final ProcessedCallbackRepository processedCallbackRepository;
    private final ApplicationEventPublisher events;

    public CallbackService(PaymentRepository paymentRepository, ProcessedCallbackRepository processedCallbackRepository,
                           ApplicationEventPublisher events) {
        this.paymentRepository = paymentRepository;
        this.processedCallbackRepository = processedCallbackRepository;
        this.events = events;
    }

    @Transactional
    public CallbackResult handle(String provider, CallbackRequest request) {
        Optional<Payment> payment = paymentRepository.findById(request.paymentId());
        if (payment.isEmpty()) {
            throw new PaymentNotFoundException(request.paymentId().toString());
        }
        boolean existed = processedCallbackRepository.existsByProviderAndEventId(provider, request.eventId());
        if (existed) {
            return CallbackResult.DUPLICATE;
        }
        Payment p = payment.get();
        PaymentStatus oldStatus = p.getStatus();
        PaymentStatus target = switch (request.outcome()) {
            case APPROVED -> PaymentStatus.SUCCESS;
            case DECLINED -> PaymentStatus.FAILED;
        };
        p.transitionTo(target);

        paymentRepository.save(p);
        ProcessedCallback callback = new ProcessedCallback(provider, request.eventId(), request.paymentId(),
                request.outcome());
        processedCallbackRepository.save(callback);
        log.info("Publishing status change for payment {}", request.paymentId());
        events.publishEvent(new PaymentStatusChanged(p.getId(), oldStatus.name(), target.name(),
                Instant.now()));
        log.info("Sent to SQS for payment {}", request.paymentId());

        return CallbackResult.APPLIED;
    }
}
