package com.meudindin.api.finance.service;

import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.InvoiceBank;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.service.invoiceimport.InvoiceImportProperties;
import com.meudindin.api.finance.service.invoiceimport.InvoicePdfParser;
import com.meudindin.api.finance.service.invoiceimport.InvoicePdfParserFactory;
import com.meudindin.api.finance.web.InvoiceBatchFailureResponse;
import com.meudindin.api.finance.web.InvoiceBatchItemRequest;
import com.meudindin.api.finance.web.InvoiceBatchRequest;
import com.meudindin.api.finance.web.InvoiceBatchResponse;
import com.meudindin.api.finance.web.InvoiceParseResponse;
import com.meudindin.api.finance.web.TransactionResponse;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class InvoiceImportService {

    private final InvoicePdfParserFactory parserFactory;
    private final TransactionService transactionService;
    private final InvoiceImportProperties properties;

    public InvoiceImportService(
            InvoicePdfParserFactory parserFactory,
            TransactionService transactionService,
            InvoiceImportProperties properties
    ) {
        this.parserFactory = parserFactory;
        this.transactionService = transactionService;
        this.properties = properties;
    }

    public InvoiceParseResponse parse(String bank, MultipartFile file) {
        InvoiceBank invoiceBank = resolveBank(bank);
        validateFile(file);
        InvoicePdfParser parser = parserFactory.resolve(invoiceBank);
        byte[] bytes = readBytes(file);
        return parser.parse(bytes);
    }

    public InvoiceBatchResponse batchCreate(Long userId, InvoiceBatchRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new ValidationException("items must not be empty");
        }
        if (request.items().size() > properties.getMaxBatchItems()) {
            throw new ValidationException("items exceeds the maximum of " + properties.getMaxBatchItems());
        }

        List<InvoiceBatchItemRequest> items = request.items();
        for (InvoiceBatchItemRequest item : items) {
            if (item != null && item.status() != null) {
                throw new ValidationException("status cannot be set directly");
            }
            if (item != null && item.installment() != null && item.recurrence() != null) {
                throw new ValidationException("installment and recurrence cannot be used together");
            }
        }

        List<TransactionResponse> created = new ArrayList<>();
        List<InvoiceBatchFailureResponse> failures = new ArrayList<>();

        for (int index = 0; index < items.size(); index++) {
            InvoiceBatchItemRequest item = items.get(index);
            try {
                TransactionUpsertRequest upsert = toUpsertRequest(item);
                created.add(transactionService.create(userId, upsert));
            } catch (RuntimeException ex) {
                failures.add(new InvoiceBatchFailureResponse(index, messageOf(ex)));
            }
        }

        return new InvoiceBatchResponse(created, failures);
    }

    private TransactionUpsertRequest toUpsertRequest(InvoiceBatchItemRequest item) {
        TransactionType type = item.type() != null ? item.type() : TransactionType.DESPESA;
        return new TransactionUpsertRequest(
                type,
                item.amount(),
                item.description(),
                item.transactionDate(),
                item.dueDate(),
                null,
                item.tags(),
                item.recurrence(),
                item.installment(),
                null
        );
    }

    private InvoiceBank resolveBank(String bank) {
        if (bank == null || bank.isBlank()) {
            throw new ValidationException("bank is required");
        }
        try {
            return InvoiceBank.valueOf(bank.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("unsupported bank: " + bank);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("file is required");
        }
        if (file.getSize() > properties.getMaxFileSizeBytes()) {
            throw new ValidationException("file exceeds the maximum size");
        }
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        boolean looksLikePdf = (contentType != null && contentType.toLowerCase(Locale.ROOT).contains("pdf"))
                || (filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".pdf"));
        if (!looksLikePdf) {
            throw new ValidationException("file must be a PDF");
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ValidationException("could not read the uploaded file");
        }
    }

    private String messageOf(RuntimeException ex) {
        return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
