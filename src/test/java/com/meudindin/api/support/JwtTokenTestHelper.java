package com.meudindin.api.support;

import com.meudindin.api.security.JwtCookieNames;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;

public final class JwtTokenTestHelper {

    private static final String TEST_SECRET = "01234567890123456789012345678901";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(Base64.getEncoder().encodeToString(TEST_SECRET.getBytes(StandardCharsets.UTF_8)))
    );

    private JwtTokenTestHelper() {
    }

    public static Cookie accessTokenCookie(Long userId) {
        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(KEY)
                .compact();
        return new Cookie(JwtCookieNames.ACCESS_TOKEN, token);
    }
}
