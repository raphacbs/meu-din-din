package com.meudindin.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class JwtCookieAuthenticationFilterTest {

    private static final String COOKIE_TOKEN = "cookie-jwt";
    private static final String BEARER_TOKEN = "bearer-jwt";
    private static final Long USER_ID = 42L;

    @Mock
    private JwtService jwtService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    private JwtCookieAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtCookieAuthenticationFilter(jwtService);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readTokenReturnsCookieWhenCookiePresent() {
        when(request.getCookies()).thenReturn(new Cookie[] {new Cookie(JwtCookieNames.ACCESS_TOKEN, COOKIE_TOKEN)});

        assertThat(filter.readToken(request)).contains(COOKIE_TOKEN);
    }

    @Test
    void readTokenReturnsBearerWhenOnlyBearerPresent() {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + BEARER_TOKEN);

        assertThat(filter.readToken(request)).contains(BEARER_TOKEN);
    }

    @Test
    void readTokenPrefersCookieWhenBothPresent() {
        when(request.getCookies()).thenReturn(new Cookie[] {new Cookie(JwtCookieNames.ACCESS_TOKEN, COOKIE_TOKEN)});

        assertThat(filter.readToken(request)).contains(COOKIE_TOKEN);
    }

    @Test
    void readTokenReturnsEmptyWhenNeitherPresent() {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn(null);

        assertThat(filter.readToken(request)).isEmpty();
    }

    @Test
    void doFilterAuthenticatesWithCookieToken() throws Exception {
        when(request.getCookies()).thenReturn(new Cookie[] {new Cookie(JwtCookieNames.ACCESS_TOKEN, COOKIE_TOKEN)});
        when(jwtService.parseUserId(COOKIE_TOKEN)).thenReturn(USER_ID);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(((UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getUserId())
                .isEqualTo(USER_ID);
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(any(Integer.class));
    }

    @Test
    void doFilterAuthenticatesWithBearerToken() throws Exception {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + BEARER_TOKEN);
        when(jwtService.parseUserId(BEARER_TOKEN)).thenReturn(USER_ID);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(filterChain).doFilter(request, response);
        verify(response, never()).sendError(any(Integer.class));
    }

    @Test
    void doFilterUsesCookieWhenBothPresent() throws Exception {
        when(request.getCookies()).thenReturn(new Cookie[] {new Cookie(JwtCookieNames.ACCESS_TOKEN, COOKIE_TOKEN)});
        when(jwtService.parseUserId(COOKIE_TOKEN)).thenReturn(USER_ID);

        filter.doFilterInternal(request, response, filterChain);

        verify(jwtService).parseUserId(COOKIE_TOKEN);
        verify(jwtService, never()).parseUserId(BEARER_TOKEN);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterReturnsUnauthorizedForInvalidBearerToken() throws Exception {
        when(request.getCookies()).thenReturn(null);
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer invalid");
        when(jwtService.parseUserId("invalid")).thenThrow(new RuntimeException("invalid token"));

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED);
        verify(filterChain, never()).doFilter(request, response);
    }
}
