package com.meudindin.api.finance.service.invoiceimport;

import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.InvoiceBank;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Resolves the {@link InvoicePdfParser} for a requested bank. New parsers are picked up automatically
 * through Spring dependency injection.
 */
@Component
public class InvoicePdfParserFactory {

    private final Map<InvoiceBank, InvoicePdfParser> parsersByBank = new EnumMap<>(InvoiceBank.class);

    public InvoicePdfParserFactory(List<InvoicePdfParser> parsers) {
        for (InvoicePdfParser parser : parsers) {
            parsersByBank.put(parser.bank(), parser);
        }
    }

    public InvoicePdfParser resolve(InvoiceBank bank) {
        InvoicePdfParser parser = parsersByBank.get(bank);
        if (parser == null) {
            throw new ValidationException("unsupported bank: " + bank);
        }
        return parser;
    }
}
