package com.ricemill.security.jwt;

import com.ricemill.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import java.util.Set;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtTokenServiceTest {
    @Test
    void includesUsernameAndPermissionsInSignedToken() {
        SecretKey key = new SecretKeySpec("test-secret-that-is-long-enough-for-hmac".getBytes(), "HmacSHA256");
        JwtTokenService service = new JwtTokenService(key, new JwtProperties("unused", 10, 14));

        String token = service.issue("operator", Set.of("DASHBOARD_VIEW"));
        var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();

        assertEquals("operator", claims.getSubject());
        assertEquals(Set.of("DASHBOARD_VIEW"), Set.copyOf(claims.get("permissions", java.util.List.class)));
        assertEquals(600L, service.expiresInSeconds());
    }
}
