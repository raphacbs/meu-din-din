package com.meudindin.api.users.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record UserPreferencesRequest(
        @NotNull Boolean blockPastMonthMutations
) {
}
