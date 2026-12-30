package com.huong.callbackservice.service;

import com.huong.callbackservice.domain.PaymentResult;
import com.huong.callbackservice.dto.CreatePaymentRequest;
import com.huong.callbackservice.exception.IdempotencyConflictException;
import com.huong.callbackservice.domain.Payment;
import com.huong.callbackservice.exception.PaymentNotFoundException;
import com.huong.callbackservice.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final PaymentRepository repository;

    public PaymentService(PaymentRepository repository) {
        this.repository = repository;
    }

    public PaymentResult create(String idempotencyKey, String userId, CreatePaymentRequest req) {
        String hash = hash(req, userId);
        log.info("Request hash: {}", hash);
        Optional<Payment> existing = repository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), hash);
        }
        try {
            Payment saved = repository.save(Payment.pending(
                    userId, req.amount(), req.currency(),
                    req.paymentMethod(), idempotencyKey, hash
            ));
            return new PaymentResult(saved, true);
        } catch (DataIntegrityViolationException e) {
            Payment winner = repository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                    .orElseThrow(() -> e);
            return replay(winner, hash);
        }
    }

    private PaymentResult replay(Payment p, String hash) {
        if (!p.getRequestHash().equals(hash)) {
            throw new IdempotencyConflictException(
                    "Idempotency-Key was already used with a different request body");
        }
        return new PaymentResult(p, false);
    }

    private String hash(CreatePaymentRequest req, String userId) {
        String canonical = String.join("|", userId,
                req.amount().stripTrailingZeros().toPlainString(),
                req.currency(), req.paymentMethod().name());
        log.info("canonical string: {}", canonical);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Transactional(readOnly = true)
    public Payment get(UUID id, String userId) {
        return repository.findById(id)
                .filter(payment -> payment.getUserId().equals(userId))
                .orElseThrow(() -> new PaymentNotFoundException(id.toString()));
    }
}
