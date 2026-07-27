package com.meudindin.api.security;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtCookieWriter {

    private final AppSecurityProperties properties;

    public JwtCookieWriter(AppSecurityProperties properties) {
        this.properties = properties;
    }

    public void writeAccessToken(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildCookie(token, properties.getAccessTokenMaxAgeSeconds()).toString());
    }

    public void clearAccessToken(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildCookie("", 0).toString());
    }

    private ResponseCookie buildCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(JwtCookieNames.ACCESS_TOKEN, value)
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite(properties.getCookieSameSite())
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }
}
