package com.meudindin.api.finance.web;

import java.util.List;

public record TransactionBatchDeleteResponse(
        List<Long> succeeded,
        List<TransactionBatchFailureResponse> failures
) {
}
