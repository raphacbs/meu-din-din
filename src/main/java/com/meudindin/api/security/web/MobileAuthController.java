package com.meudindin.api.security.web;

import com.meudindin.api.common.EmailAlreadyRegisteredException;
import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.common.InvalidCredentialsException;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.security.JwtService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/mobile")
public class MobileAuthController {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public MobileAuthController(
            UserRepository userRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/session")
    @ResponseStatus(HttpStatus.OK)
    public EnvelopeResponse<MobileSessionResponse> createSession(
            @RequestHeader("X-Client-Id") String clientId,
            @RequestBody @Valid LoginRequest request
    ) {
        validateClientId(clientId);

        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return issueMobileSession(user);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public EnvelopeResponse<MobileSessionResponse> register(
            @RequestHeader("X-Client-Id") String clientId,
            @RequestBody @Valid RegisterRequest request
    ) {
        validateClientId(clientId);

        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }

        UserEntity user = new UserEntity();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        return issueMobileSession(user);
    }

    private EnvelopeResponse<MobileSessionResponse> issueMobileSession(UserEntity user) {
        String token = jwtService.createToken(user.getId());
        return EnvelopeResponse.of(new MobileSessionResponse(user.getId(), user.getEmail(), token));
    }

    private void validateClientId(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("X-Client-Id is required");
        }
        try {
            UUID uuid = UUID.fromString(clientId);
            if (uuid.version() != 4) {
                throw new IllegalArgumentException("X-Client-Id must be a UUID v4");
            }
        } catch (IllegalArgumentException ex) {
            if ("X-Client-Id must be a UUID v4".equals(ex.getMessage())) {
                throw ex;
            }
            throw new IllegalArgumentException("X-Client-Id must be a valid UUID v4");
        }
    }
}
