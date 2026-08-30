package com.fintech.fraud_detection.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fraudDetectionOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fraud Detection Microservice API")
                        .description("Real-time event-driven fraud analysis, risk evaluation, and alert management service.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Fintech Compliance & Risk")
                                .email("compliance@fintech.com"))
                        .license(new License().name("Apache 2.0")));
    }
}
