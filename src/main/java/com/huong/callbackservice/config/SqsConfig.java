package com.huong.callbackservice.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
@ConditionalOnProperty("app.sqs.queue-url")
class SqsConfig {
    @Bean
    SqsClient sqsClient() {
        return SqsClient.create(); // region and credentials from the environment
    }
}
