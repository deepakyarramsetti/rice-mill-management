package com.ricemill.security.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import com.ricemill.security.repository.UserJpaRepository;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final SecretKey signingKey;
    private final UserJpaRepository users;

    public JwtAuthenticationFilter(SecretKey signingKey, UserJpaRepository users) {
        this.signingKey = signingKey;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = Jwts.parser().verifyWith(signingKey).build()
                    .parseSignedClaims(header.substring(7)).getPayload();
                String username = claims.getSubject();
                boolean active = users.findByUsername(username).map(user -> user.isActive()).orElse(false);
                if (!active) {
                    unauthorized(response);
                    return;
                }
                boolean passwordChangeRequired = Boolean.TRUE.equals(claims.get("password_change_required", Boolean.class));
                Object claim = claims.get("permissions");
                Collection<?> permissions = passwordChangeRequired
                    ? List.of("PASSWORD_CHANGE")
                    : claim instanceof Collection<?> values ? values : List.of();
                List<SimpleGrantedAuthority> authorities = permissions.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(SimpleGrantedAuthority::new)
                    .toList();
                SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(username, null, authorities));
            } catch (JwtException | IllegalArgumentException exception) {
                SecurityContextHolder.clearContext();
                unauthorized(response);
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"success\":false,\"errorCode\":\"UNAUTHORIZED\",\"message\":\"Authentication is required.\",\"fieldErrors\":{},\"timestamp\":\""
            + java.time.Instant.now() + "\"}");
    }
}
