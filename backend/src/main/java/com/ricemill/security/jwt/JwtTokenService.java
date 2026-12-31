package com.ricemill.security.jwt;

import com.ricemill.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {
    private final SecretKey signingKey;
    private final JwtProperties properties;

    public JwtTokenService(SecretKey signingKey, JwtProperties properties) {
        this.signingKey = signingKey;
        this.properties = properties;
    }

    public String issue(String username, Set<String> permissions) {
        return issue(username, permissions, false);
    }

    public String issue(String username, Set<String> permissions, boolean passwordChangeRequired) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(username)
            .claim("permissions", permissions)
            .claim("password_change_required", passwordChangeRequired)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(properties.accessMinutes() * 60)))
            .signWith(signingKey)
            .compact();
    }

    public long expiresInSeconds() {
        return properties.accessMinutes() * 60;
    }
}
