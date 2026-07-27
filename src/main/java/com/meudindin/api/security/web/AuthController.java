package com.meudindin.api.security.web;

import com.meudindin.api.common.EmailAlreadyRegisteredException;
import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.common.InvalidCredentialsException;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.security.JwtCookieWriter;
import com.meudindin.api.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final JwtCookieWriter jwtCookieWriter;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            UserRepository userRepository,
            JwtService jwtService,
            JwtCookieWriter jwtCookieWriter,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.jwtCookieWriter = jwtCookieWriter;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public EnvelopeResponse<SessionResponse> register(
            @RequestBody @Valid RegisterRequest request,
            HttpServletResponse response
    ) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }

        UserEntity user = new UserEntity();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        return issueSession(user, response);
    }

    @PostMapping("/session")
    @ResponseStatus(HttpStatus.OK)
    public EnvelopeResponse<SessionResponse> createSession(
            @RequestBody @Valid LoginRequest request,
            HttpServletResponse response
    ) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return issueSession(user, response);
    }

    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSession(HttpServletResponse response) {
        jwtCookieWriter.clearAccessToken(response);
    }

    private EnvelopeResponse<SessionResponse> issueSession(UserEntity user, HttpServletResponse response) {
        jwtCookieWriter.writeAccessToken(response, jwtService.createToken(user.getId()));
        return EnvelopeResponse.of(new SessionResponse(user.getId(), user.getEmail()));
    }
}
