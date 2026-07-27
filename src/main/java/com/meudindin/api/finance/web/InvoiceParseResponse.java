package com.meudindin.api.finance.web;

import java.time.LocalDate;
import java.util.List;

public record InvoiceParseResponse(
        LocalDate dueDate,
        List<InvoiceParsedItemResponse> items
) {
}
