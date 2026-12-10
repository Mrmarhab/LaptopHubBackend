package com.laptophub.laptophub_backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {
    @Bean
    public OpenAPI laptopHubOpenAPI() {
        return new OpenAPI().info(new Info().title("LaptopHub REST API").version("v1")
                .description("REST API documentation for LaptopHub E-commerce Platform")
                .contact(new Contact().name("LaptopHub Development Team")));
    }
}
