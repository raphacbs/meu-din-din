package com.meudindin.api.finance.service.invoiceimport;

import com.meudindin.api.finance.domain.InvoiceBank;
import com.meudindin.api.finance.web.InvoiceParseResponse;

/**
 * Extracts invoice entries from a bank statement PDF. Implementations are isolated per bank so new
 * banks can be added without changing the external parse contract ({@code file} + {@code bank}).
 */
public interface InvoicePdfParser {

    InvoiceBank bank();

    /**
     * Parses the raw PDF bytes into normalized invoice entries. Implementations MUST NOT persist the
     * PDF nor any transaction.
     *
     * @throws com.meudindin.api.common.ValidationException when the bytes are not a readable PDF.
     */
    InvoiceParseResponse parse(byte[] pdfBytes);
}
