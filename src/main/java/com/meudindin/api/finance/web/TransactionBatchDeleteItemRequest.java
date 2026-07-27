package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.meudindin.api.finance.domain.TransactionBatchDeleteScope;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record TransactionBatchDeleteItemRequest(
        @NotNull Long id,
        @NotNull TransactionBatchDeleteScope scope
) {
}
