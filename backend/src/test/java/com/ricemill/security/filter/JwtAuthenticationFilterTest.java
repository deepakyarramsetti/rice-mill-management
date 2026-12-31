package com.ricemill.security.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.UserJpaRepository;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {
    private final SecretKey signingKey = new SecretKeySpec(
        "test-signing-key-at-least-32-bytes-long".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private final UserJpaRepository users = mock(UserJpaRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(signingKey, users);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unexpiredAccessTokenIsRejectedImmediatelyAfterUserDeactivation() throws Exception {
        UserEntity user = mock(UserEntity.class);
        when(user.isActive()).thenReturn(false);
        when(users.findByUsername("operator")).thenReturn(Optional.of(user));
        MockHttpServletRequest request = requestWithToken("operator");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void reactivatedUserIsAcceptedImmediatelyByTheAccessTokenFilter() throws Exception {
        UserEntity user = mock(UserEntity.class);
        when(user.isActive()).thenReturn(true);
        when(users.findByUsername("operator")).thenReturn(Optional.of(user));
        MockHttpServletRequest request = requestWithToken("operator");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        verify(chain).doFilter(request, response);
        assertEquals("operator", SecurityContextHolder.getContext().getAuthentication().getName());
    }

    private MockHttpServletRequest requestWithToken(String username) {
        String token = Jwts.builder()
            .subject(username)
            .claim("permissions", Set.of("DASHBOARD_VIEW"))
            .issuedAt(Date.from(Instant.now()))
            .expiration(Date.from(Instant.now().plusSeconds(600)))
            .signWith(signingKey)
            .compact();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
