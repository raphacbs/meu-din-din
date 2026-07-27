package com.meudindin.api.finance.web;

import java.util.List;

public record InvoiceBatchResponse(
        List<TransactionResponse> created,
        List<InvoiceBatchFailureResponse> failures
) {
}
