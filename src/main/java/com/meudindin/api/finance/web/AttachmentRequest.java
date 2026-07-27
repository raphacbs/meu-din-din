package com.meudindin.api.finance.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AttachmentRequest(
        @NotBlank String fileName,
        @NotBlank String fileUrl,
        @NotBlank String mimeType,
        @Min(1) long fileSize
) {
}
