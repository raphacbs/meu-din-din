package com.meudindin.api.finance.web;

import java.util.List;

public record TransactionBatchSettleResponse(
        List<Long> succeeded,
        List<TransactionBatchFailureResponse> failures
) {
}
