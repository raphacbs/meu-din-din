package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record TransactionBatchDeleteRequest(
        @NotEmpty @Valid List<TransactionBatchDeleteItemRequest> items
) {
}
