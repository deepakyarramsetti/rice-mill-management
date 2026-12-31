package com.ricemill.security.config;

import com.ricemill.config.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigurationTest {
    private final SecurityConfiguration configuration = new SecurityConfiguration();

    @Test
    void requiresAnEnvironmentProvidedJwtSecretOfAtLeastThirtyTwoBytes() {
        MockEnvironment environment = new MockEnvironment();
        assertThatThrownBy(() -> configuration.jwtSigningKey(new JwtProperties("", 30, 14), environment))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> configuration.jwtSigningKey(new JwtProperties("short", 30, 14), environment))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void acceptsAConfiguredSecretWithAtLeastThirtyTwoBytes() {
        assertThat(configuration.jwtSigningKey(new JwtProperties("a".repeat(32), 30, 14), new MockEnvironment()))
            .isNotNull();
    }

    @Test
    void generatesARandomSecretOnlyInTheDevelopmentProfile() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");

        byte[] firstKey = configuration.jwtSigningKey(new JwtProperties("", 30, 14), environment).getEncoded();
        byte[] secondKey = configuration.jwtSigningKey(new JwtProperties("", 30, 14), environment).getEncoded();

        assertThat(firstKey).hasSize(32);
        assertThat(secondKey).hasSize(32).isNotEqualTo(firstKey);
    }
}
