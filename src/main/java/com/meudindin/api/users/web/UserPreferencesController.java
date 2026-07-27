package com.meudindin.api.users.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.security.CurrentUserProvider;
import com.meudindin.api.users.service.UserPreferencesService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me/preferences")
public class UserPreferencesController {

    private final CurrentUserProvider currentUserProvider;
    private final UserPreferencesService userPreferencesService;

    public UserPreferencesController(
            CurrentUserProvider currentUserProvider,
            UserPreferencesService userPreferencesService
    ) {
        this.currentUserProvider = currentUserProvider;
        this.userPreferencesService = userPreferencesService;
    }

    @GetMapping
    public EnvelopeResponse<UserPreferencesResponse> get() {
        return EnvelopeResponse.of(userPreferencesService.get(currentUserProvider.userId()));
    }

    @PutMapping
    public EnvelopeResponse<UserPreferencesResponse> update(@RequestBody @Valid UserPreferencesRequest request) {
        return EnvelopeResponse.of(
                userPreferencesService.update(currentUserProvider.userId(), request)
        );
    }
}
