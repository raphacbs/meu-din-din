package com.meudindin.api.finance.web;

import jakarta.validation.constraints.NotBlank;

public record TagRenameRequest(
        @NotBlank String from,
        @NotBlank String to
) {
}
