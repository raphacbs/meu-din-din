package com.meudindin.api.finance.web;

import jakarta.validation.constraints.NotBlank;

public record AttachmentUpdateRequest(
        @NotBlank String fileName
) {
}
