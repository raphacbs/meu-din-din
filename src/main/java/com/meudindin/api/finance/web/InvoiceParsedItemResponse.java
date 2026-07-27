package com.meudindin.api.finance.web;

import com.meudindin.api.finance.domain.InvoiceEntryKind;
import com.meudindin.api.finance.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceParsedItemResponse(
        int sourceIndex,
        String description,
        BigDecimal amount,
        LocalDate transactionDate,
        LocalDate dueDate,
        TransactionType type,
        InvoiceEntryKind entryKind,
        List<String> tags
) {
}
