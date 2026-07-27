package com.meudindin.api.finance.web;

public record InvoiceBatchFailureResponse(
        int index,
        String message
) {
}
