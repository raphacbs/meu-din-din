package com.meudindin.api.finance.web;

public record TransactionBatchFailureResponse(
        Long id,
        String message
) {
}
