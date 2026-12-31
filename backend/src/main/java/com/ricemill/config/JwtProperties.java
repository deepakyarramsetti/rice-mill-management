package com.ricemill.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ricemill.jwt")
public record JwtProperties(String secret, long accessMinutes, long refreshDays) {
}
