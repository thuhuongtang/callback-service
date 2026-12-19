package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.*;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.repository.PaymentRepository;
import com.huong.callbackservice.repository.ProcessedCallbackRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CallbackService {

    private final PaymentRepository paymentRepository;
    private final ProcessedCallbackRepository processedCallbackRepository;

    public CallbackService(PaymentRepository paymentRepository, ProcessedCallbackRepository processedCallbackRepository) {
        this.paymentRepository = paymentRepository;
        this.processedCallbackRepository = processedCallbackRepository;
    }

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
        PaymentStatus target = switch (request.outcome()) {
            case APPROVED -> PaymentStatus.SUCCESS;
            case DECLINED -> PaymentStatus.FAILED;
        };
        p.transitionTo(target);
        paymentRepository.save(p);
        ProcessedCallback callback = new ProcessedCallback(provider, request.eventId(), request.paymentId(),
                request.outcome());
        processedCallbackRepository.save(callback);

        return CallbackResult.APPLIED;
    }
}
