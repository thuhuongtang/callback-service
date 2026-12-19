package com.huong.callbackservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "callback")
public record CallbackProperties(String hmacSecret) {
}
