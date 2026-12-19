package com.huong.callbackservice.controller;

import com.huong.callbackservice.domain.CallbackRequest;
import com.huong.callbackservice.domain.CallbackResult;
import com.huong.callbackservice.service.CallbackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/callbacks")
public class CallbackController {
    private final CallbackService callbackService;

    public CallbackController(CallbackService callbackService) {
        this.callbackService = callbackService;
    }

    @PostMapping("/{provider}")
    CallbackResult receive(@PathVariable @NotBlank String provider,
                           @Valid @RequestBody CallbackRequest request) {
        return callbackService.handle(provider, request);
    }
}
