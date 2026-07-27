package com.meudindin.api.finance.service.invoiceimport;

import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.InvoiceBank;
import com.meudindin.api.finance.domain.InvoiceEntryKind;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.web.InvoiceParseResponse;
import com.meudindin.api.finance.web.InvoiceParsedItemResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/**
 * Parses Banco Inter credit-card invoice PDFs. Entries are located by the "Despesas da fatura" section
 * content (never by hardcoded page numbers) and each detected line is mapped to a normalized entry.
 */
@Component
public class InterInvoicePdfParser implements InvoicePdfParser {

    private static final Pattern DATE_LINE = Pattern.compile(
            "^\\s*(\\d{1,2})\\s+de\\s+([A-Za-z\u00e7\u00c7]{3,4})\\.?\\s+(\\d{4})\\b"
    );

    private static final Pattern VALUE = Pattern.compile(
            "([+\\-])?\\s*R\\$\\s*([\\d.]*\\d,\\d{2})"
    );

    private static final Pattern DUE_DATE = Pattern.compile("(\\d{2})/(\\d{2})/(\\d{4})");

    private static final Pattern SECTION_START = Pattern.compile("despesas da fatura");

    private static final List<String> SECTION_END_MARKERS = List.of(
            "pr\u00f3xima fatura",
            "proxima fatura",
            "limite de cr\u00e9dito total",
            "limite de credito total",
            "encargos financeiros",
            "fale com a gente",
            "descritivo detalhado"
    );

    private static final Map<String, Integer> MONTHS = Map.ofEntries(
            Map.entry("jan", 1),
            Map.entry("fev", 2),
            Map.entry("mar", 3),
            Map.entry("abr", 4),
            Map.entry("mai", 5),
            Map.entry("jun", 6),
            Map.entry("jul", 7),
            Map.entry("ago", 8),
            Map.entry("set", 9),
            Map.entry("out", 10),
            Map.entry("nov", 11),
            Map.entry("dez", 12)
    );

    @Override
    public InvoiceBank bank() {
        return InvoiceBank.INTER;
    }

    @Override
    public InvoiceParseResponse parse(byte[] pdfBytes) {
        return parseText(extractText(pdfBytes));
    }

    /**
     * Parses already-extracted invoice text. Exposed for testing the section/line detection with
     * synthetic layouts (e.g. the "Despesas da fatura" section starting on different pages).
     */
    InvoiceParseResponse parseText(String text) {
        List<String> lines = text.lines().toList();
        LocalDate dueDate = extractDueDate(lines);
        List<InvoiceParsedItemResponse> items = extractItems(lines, dueDate);
        return new InvoiceParseResponse(dueDate, items);
    }

    private String extractText(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        } catch (IOException | RuntimeException ex) {
            throw new ValidationException("could not read the invoice PDF");
        }
    }

    private LocalDate extractDueDate(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            String normalized = lines.get(i).toLowerCase(Locale.ROOT);
            if (!normalized.contains("data de vencimento")) {
                continue;
            }
            for (int j = i; j < Math.min(lines.size(), i + 3); j++) {
                Matcher matcher = DUE_DATE.matcher(lines.get(j));
                if (matcher.find()) {
                    return LocalDate.of(
                            Integer.parseInt(matcher.group(3)),
                            Integer.parseInt(matcher.group(2)),
                            Integer.parseInt(matcher.group(1))
                    );
                }
            }
        }
        return null;
    }

    private List<InvoiceParsedItemResponse> extractItems(List<String> lines, LocalDate dueDate) {
        List<InvoiceParsedItemResponse> items = new ArrayList<>();
        boolean inSection = false;
        int sourceIndex = 0;

        for (String rawLine : lines) {
            String lower = rawLine.toLowerCase(Locale.ROOT);

            if (SECTION_START.matcher(lower).find()) {
                inSection = true;
                continue;
            }
            if (inSection && isSectionEnd(lower)) {
                inSection = false;
                continue;
            }
            if (!inSection) {
                continue;
            }

            InvoiceParsedItemResponse item = parseEntryLine(rawLine, dueDate, sourceIndex);
            if (item != null) {
                items.add(item);
                sourceIndex++;
            }
        }
        return items;
    }

    private boolean isSectionEnd(String lowerLine) {
        for (String marker : SECTION_END_MARKERS) {
            if (lowerLine.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private InvoiceParsedItemResponse parseEntryLine(String line, LocalDate dueDate, int sourceIndex) {
        Matcher dateMatcher = DATE_LINE.matcher(line);
        if (!dateMatcher.find()) {
            return null;
        }
        LocalDate transactionDate = parseDate(dateMatcher);
        if (transactionDate == null) {
            return null;
        }

        Matcher valueMatcher = VALUE.matcher(line);
        valueMatcher.region(dateMatcher.end(), line.length());
        String sign = null;
        String amountText = null;
        int valueStart = -1;
        while (valueMatcher.find()) {
            sign = valueMatcher.group(1);
            amountText = valueMatcher.group(2);
            valueStart = valueMatcher.start();
        }
        if (amountText == null) {
            return null;
        }

        BigDecimal amount = parseAmount(amountText);
        InvoiceEntryKind entryKind = "+".equals(sign) ? InvoiceEntryKind.CREDIT : InvoiceEntryKind.DEBIT;
        String description = cleanDescription(line.substring(dateMatcher.end(), valueStart));

        return new InvoiceParsedItemResponse(
                sourceIndex,
                description,
                amount,
                transactionDate,
                dueDate,
                TransactionType.DESPESA,
                entryKind,
                List.of()
        );
    }

    private LocalDate parseDate(Matcher dateMatcher) {
        int day = Integer.parseInt(dateMatcher.group(1));
        String monthKey = dateMatcher.group(2).toLowerCase(Locale.ROOT);
        Integer month = MONTHS.get(monthKey);
        if (month == null) {
            return null;
        }
        int year = Integer.parseInt(dateMatcher.group(3));
        return LocalDate.of(year, month, day);
    }

    private BigDecimal parseAmount(String amountText) {
        String normalized = amountText.replace(".", "").replace(",", ".");
        return new BigDecimal(normalized);
    }

    private String cleanDescription(String rawDescription) {
        String collapsed = rawDescription.replaceAll("\\s+", " ").trim();
        int end = collapsed.length();
        while (end > 0) {
            char c = collapsed.charAt(end - 1);
            if (c == '-' || c == '\u2013' || c == '|' || c == ' ') {
                end--;
            } else {
                break;
            }
        }
        return collapsed.substring(0, end).trim();
    }
}
