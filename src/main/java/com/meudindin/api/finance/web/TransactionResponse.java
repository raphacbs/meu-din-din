package com.meudindin.api.finance.web;

import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TransactionResponse(
        Long id,
        TransactionType type,
        BigDecimal amount,
        String description,
        LocalDate transactionDate,
        LocalDate dueDate,
        TransactionStatus status,
        LocalDate paymentDate,
        Instant canceledAt,
        List<String> tags,
        TransactionGroupResponse group,
        Integer installmentNumber,
        Integer installmentCount
) {
}
