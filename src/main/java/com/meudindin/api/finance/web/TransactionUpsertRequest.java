package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record TransactionUpsertRequest(
        @NotNull TransactionType type,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        String description,
        @NotNull LocalDate transactionDate,
        LocalDate dueDate,
        LocalDate paymentDate,
        List<String> tags,
        RecurrenceRequest recurrence,
        InstallmentRequest installment,
        TransactionStatus status
) {
}
