package com.huong.callbackservice.controller;

import com.huong.callbackservice.config.CallbackSignatureVerifier;
import com.huong.callbackservice.domain.CallbackRequest;
import com.huong.callbackservice.domain.CallbackResult;
import com.huong.callbackservice.exception.InvalidCallbackPayloadException;
import com.huong.callbackservice.exception.InvalidCallbackHeaderException;
import com.huong.callbackservice.service.CallbackService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/callbacks")
public class CallbackController {
    private final CallbackService callbackService;
    private final CallbackSignatureVerifier verifier;
    private final ObjectMapper objectMapper;


    public CallbackController(CallbackService callbackService, CallbackSignatureVerifier verifier) {
        this.callbackService = callbackService;
        this.verifier = verifier;
        this.objectMapper=new ObjectMapper();
    }

    @PostMapping("/{provider}")
    CallbackResult receive(@PathVariable @NotBlank String provider,
                           @RequestHeader(value = "X-Signature", required = false) String signature,
                           @RequestHeader(value = "X-Timestamp", required = false) String timestamp,
                           @RequestBody byte[] rawBody) {
        if(!verifier.isValid(provider, rawBody, signature, timestamp)) {
            throw new InvalidCallbackHeaderException("Invalid callback header");
        }
        CallbackRequest request;
        try {
            request = objectMapper.readValue(rawBody, CallbackRequest.class);
        } catch (Exception ex) {
            throw new InvalidCallbackPayloadException("Malformed callback body", ex);
        }
        return callbackService.handle(provider, request);
    }
}
