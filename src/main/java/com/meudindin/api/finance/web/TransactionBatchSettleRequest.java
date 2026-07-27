package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record TransactionBatchSettleRequest(
        @NotEmpty List<Long> ids,
        LocalDate paymentDate
) {
}
