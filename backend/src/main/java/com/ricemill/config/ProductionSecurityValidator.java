package com.ricemill.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProductionSecurityValidator implements org.springframework.boot.CommandLineRunner {
    private final boolean secureCookie;
    private final List<String> allowedOrigins;

    public ProductionSecurityValidator(
        @Value("${ricemill.auth.cookie-secure:false}") boolean secureCookie,
        CorsProperties corsProperties
    ) {
        this.secureCookie = secureCookie;
        this.allowedOrigins = corsProperties.allowedOrigins();
    }

    @Override
    public void run(String... args) {
        if (!secureCookie) throw new IllegalStateException("COOKIE_SECURE=true is required in the prod profile.");
        if (allowedOrigins.isEmpty() || allowedOrigins.contains("*")) {
            throw new IllegalStateException("CORS_ALLOWED_ORIGINS must contain explicit production origins.");
        }
    }
}
