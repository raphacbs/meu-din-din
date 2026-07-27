package com.meudindin.api.support;

import com.meudindin.api.finance.domain.UserEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class TestUserHelper {

    public static final String DEFAULT_PASSWORD = "password123";

    private static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private TestUserHelper() {
    }

    public static UserEntity userWithPassword(String email, String password) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(PASSWORD_ENCODER.encode(password));
        return user;
    }

    public static UserEntity userWithDefaultPassword(String email) {
        return userWithPassword(email, DEFAULT_PASSWORD);
    }
}
