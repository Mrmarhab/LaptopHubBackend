package com.laptophub.laptophub_backend.config;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.util.Arrays;
@Configuration(proxyBeanMethods = false)
public class CorsConfig implements WebMvcConfigurer {
    private final String[] origins;
    public CorsConfig(@Value("${app.cors.allowed-origins:http://localhost:5173}") String origins) {
        this.origins = Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new);
        if (this.origins.length == 0 || Arrays.asList(this.origins).contains("*")) throw new IllegalArgumentException("Explicit CORS origins required");
    }
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping(ApiConstants.API_VERSION + "/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization", "Accept")
                .exposedHeaders(ApiConstants.TRACE_ID_HEADER)
                .allowCredentials(false)
                .maxAge(3600);
    }
}
