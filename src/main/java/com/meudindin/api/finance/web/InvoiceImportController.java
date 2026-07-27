package com.meudindin.api.finance.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.finance.service.InvoiceImportService;
import com.meudindin.api.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/transactions/import")
@Tag(name = "Invoice import", description = "Parse bank invoice PDFs and batch-create transactions")
public class InvoiceImportController {

    private final CurrentUserProvider currentUserProvider;
    private final InvoiceImportService invoiceImportService;

    public InvoiceImportController(
            CurrentUserProvider currentUserProvider,
            InvoiceImportService invoiceImportService
    ) {
        this.currentUserProvider = currentUserProvider;
        this.invoiceImportService = invoiceImportService;
    }

    @PostMapping(path = "/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Parse an invoice PDF into reviewable entries",
            description = """
                    Accepts a bank invoice PDF plus a supported bank code (v1: INTER) and returns the \
                    normalized entries detected in the "Despesas da fatura" section. The PDF is processed \
                    in memory and is not persisted, and no transactions are created."""
    )
    public EnvelopeResponse<InvoiceParseResponse> parse(
            @Parameter(description = "Invoice PDF file", required = true)
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Supported bank code (v1: INTER)", required = true, example = "INTER")
            @RequestParam("bank") String bank
    ) {
        currentUserProvider.userId();
        return EnvelopeResponse.of(invoiceImportService.parse(bank, file));
    }

    @PostMapping(path = "/batch", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Batch-create transactions from reviewed invoice entries",
            description = """
                    Creates multiple standalone DESPESA transactions in the authenticated user's scope, \
                    reusing the single-create validation rules (dueDate required, free-form tags). \
                    Best-effort: valid items are persisted and per-index failures are reported. \
                    Client-supplied status is rejected."""
    )
    public EnvelopeResponse<InvoiceBatchResponse> batch(
            @RequestBody @Valid InvoiceBatchRequest request
    ) {
        Long userId = currentUserProvider.userId();
        return EnvelopeResponse.of(invoiceImportService.batchCreate(userId, request));
    }
}
