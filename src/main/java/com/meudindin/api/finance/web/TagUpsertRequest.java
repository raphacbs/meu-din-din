package com.meudindin.api.finance.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TagUpsertRequest(
        @NotBlank String name,
        @NotBlank
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "color must be a hex color like #RRGGBB")
        String color
) {
}
