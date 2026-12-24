package com.huong.callbackservice.controller;

import com.huong.callbackservice.domain.PaymentResult;
import com.huong.callbackservice.dto.CreatePaymentRequest;
import com.huong.callbackservice.dto.PaymentResponse;
import com.huong.callbackservice.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 64) String idempotencyKey,
            @RequestBody @Valid CreatePaymentRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PaymentResult result = service.create(idempotencyKey, jwt.getSubject(), request);
        PaymentResponse body = PaymentResponse.from(result.payment());
        if (result.created()) {
            URI location = URI.create("/payments/" + body.id());
            return ResponseEntity.created(location).body(body);
        }
        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id,
                               @AuthenticationPrincipal Jwt jwt){
        String userId = jwt.getSubject();
        return PaymentResponse.from(service.get(id, userId));
    }
}
