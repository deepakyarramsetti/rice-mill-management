package com.ricemill.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ricemill.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
