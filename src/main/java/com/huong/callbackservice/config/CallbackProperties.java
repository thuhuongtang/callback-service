package com.huong.callbackservice.config;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Map;

@ConfigurationProperties(prefix = "callback")
@Validated
public record CallbackProperties(@NotEmpty Map<String, String> secrets,
                                 Duration timestampTolerance) {
    public CallbackProperties{
        if(timestampTolerance==null){
            timestampTolerance=Duration.ofMinutes(5);
        }
    }
}
