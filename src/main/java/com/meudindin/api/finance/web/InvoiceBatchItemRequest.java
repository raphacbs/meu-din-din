package com.meudindin.api.finance.web;

import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceBatchItemRequest(
        String description,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @NotNull LocalDate transactionDate,
        LocalDate dueDate,
        TransactionType type,
        List<String> tags,
        TransactionStatus status,
        InstallmentRequest installment,
        RecurrenceRequest recurrence
) {
}
