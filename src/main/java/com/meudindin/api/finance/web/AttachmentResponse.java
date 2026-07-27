package com.meudindin.api.finance.web;

public record AttachmentResponse(
        Long id,
        String fileName,
        String fileUrl,
        String mimeType,
        Long fileSize
) {
}
