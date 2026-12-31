package com.ricemill.security.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.config.JwtProperties;
import com.ricemill.security.dto.AuthDtos;
import com.ricemill.security.dto.AuthSession;
import com.ricemill.security.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String COOKIE_NAME = "ricemill_refresh";
    private final AuthService authService;
    private final JwtProperties jwtProperties;
    private final boolean secureCookie;

    public AuthController(AuthService authService, JwtProperties jwtProperties,
                          @org.springframework.beans.factory.annotation.Value("${ricemill.auth.cookie-secure:false}") boolean secureCookie) {
        this.authService = authService;
        this.jwtProperties = jwtProperties;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request, HttpServletRequest servletRequest,
                                      HttpServletResponse response) {
        AuthSession session = authService.login(request.username(), request.password(), remoteAddress(servletRequest));
        setRefreshCookie(response, session.refreshToken());
        return ApiResponse.success(session.response());
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthDtos.AuthResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        AuthSession session = authService.refresh(readCookie(request));
        setRefreshCookie(response, session.refreshToken());
        return ApiResponse.success(session.response());
    }

    @PostMapping("/change-password")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('PASSWORD_CHANGE')")
    public ApiResponse<AuthDtos.AuthResponse> changePassword(
        @Valid @RequestBody AuthDtos.ChangePasswordRequest request, Authentication authentication, HttpServletResponse response
    ) {
        AuthSession session = authService.changePassword(authentication.getName(),
            request.currentPassword(), request.newPassword());
        setRefreshCookie(response, session.refreshToken());
        return ApiResponse.success(session.response());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(readCookie(request));
        clearRefreshCookie(response);
        return ApiResponse.success(null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.CurrentUserResponse> me(Authentication authentication) {
        return ApiResponse.success(authService.currentUser(authentication.getName()));
    }

    private void setRefreshCookie(HttpServletResponse response, String value) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, value)
            .httpOnly(true).secure(secureCookie)
            .sameSite("Strict").path("/api/auth").maxAge(Duration.ofDays(jwtProperties.refreshDays())).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "")
            .httpOnly(true).secure(secureCookie)
            .sameSite("Strict").path("/api/auth").maxAge(Duration.ZERO).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String readCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private String remoteAddress(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
