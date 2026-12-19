package com.huong.callbackservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CallbackServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CallbackServiceApplication.class, args);
	}

}
