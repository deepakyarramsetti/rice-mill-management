package com.ricemill.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = 60_000;
    private static final int MAX_REQUESTS_PER_WINDOW = 10;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        if (!"POST".equals(request.getMethod()) || !"/api/auth/login".equals(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }

        long now = System.currentTimeMillis();
        AtomicBoolean limited = new AtomicBoolean();
        windows.compute(request.getRemoteAddr(), (address, current) -> {
            if (current == null || now - current.startedAt() >= WINDOW_MILLIS) return new Window(now, 1);
            if (current.count() >= MAX_REQUESTS_PER_WINDOW) {
                limited.set(true);
                return current;
            }
            return new Window(current.startedAt(), current.count() + 1);
        });
        if (limited.get()) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"success\":false,\"errorCode\":\"LOGIN_RATE_LIMITED\",\"message\":\"Too many sign-in attempts. Try again shortly.\",\"fieldErrors\":{},\"timestamp\":\""
                + Instant.now() + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    @Scheduled(fixedDelay = 300_000)
    void removeExpiredWindows() {
        long cutoff = System.currentTimeMillis() - WINDOW_MILLIS;
        windows.entrySet().removeIf(entry -> entry.getValue().startedAt() < cutoff);
    }

    private record Window(long startedAt, int count) {}
}
