package com.meudindin.api.finance.service.invoiceimport;

import static org.assertj.core.api.Assertions.assertThat;

import com.meudindin.api.finance.domain.InvoiceBank;
import com.meudindin.api.finance.domain.InvoiceEntryKind;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.web.InvoiceParseResponse;
import com.meudindin.api.finance.web.InvoiceParsedItemResponse;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterInvoicePdfParserTest {

    private final InterInvoicePdfParser parser = new InterInvoicePdfParser();

    private byte[] modeloBytes() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("modelo-fatura-inter.pdf")) {
            assertThat(in).as("modelo-fatura-inter.pdf must be on the classpath").isNotNull();
            return in.readAllBytes();
        }
    }

    @Test
    void parsesModeloInterInvoice() throws Exception {
        InvoiceParseResponse response = parser.parse(modeloBytes());

        assertThat(parser.bank()).isEqualTo(InvoiceBank.INTER);
        assertThat(response.dueDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(response.items()).isNotEmpty();

        InvoiceParsedItemResponse first = response.items().get(0);
        assertThat(first.sourceIndex()).isEqualTo(0);
        assertThat(first.description()).isEqualTo("99Food *99Food");
        assertThat(first.amount()).isEqualByComparingTo(new BigDecimal("38.22"));
        assertThat(first.transactionDate()).isEqualTo(LocalDate.of(2026, 5, 22));
        assertThat(first.dueDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(first.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(first.entryKind()).isEqualTo(InvoiceEntryKind.DEBIT);
        assertThat(first.tags()).isEmpty();

        List<InvoiceParsedItemResponse> credits = response.items().stream()
                .filter(item -> item.entryKind() == InvoiceEntryKind.CREDIT)
                .toList();
        assertThat(credits)
                .as("PAGAMENTO ON LINE lines are + R$ credits")
                .anyMatch(item -> item.description().contains("PAGAMENTO ON LINE")
                        && item.amount().compareTo(new BigDecimal("3148.11")) == 0);

        assertThat(response.items())
                .as("installment suffix is preserved in the description")
                .anyMatch(item -> item.description().equals("ABRIL COMUNICACOES S.A (Parcela 09 de 12)")
                        && item.amount().compareTo(new BigDecimal("9.90")) == 0);

        assertThat(response.items())
                .as("Total CARTAO footer must not be an entry")
                .noneMatch(item -> item.description().toUpperCase().contains("TOTAL CART"));

        assertThat(response.items())
                .as("Proxima fatura entries (e.g. Parcela 10 de 12) must be excluded")
                .noneMatch(item -> item.description().contains("Parcela 10 de 12"));
    }

    @Test
    void parsesSectionStartingOnLaterPageAndIgnoresProximaFatura() {
        String text = String.join("\n",
                "Resumo da fatura",
                "Data de Vencimento",
                "10/09/2026",
                "-- 1 of 5 --",
                "Limite de crédito total",
                "R$ 1.000,00",
                "-- 2 of 5 --",
                "Pontos Loop",
                "-- 3 of 5 --",
                "Despesas da fatura",
                "CARTÃO 1234****5678",
                "Data \t Movimentação \t Beneficiário \t Valor",
                "05 de jan. 2026 PADARIA CENTRAL \t - \t R$ 12,30",
                "07 de fev. 2026 PAGAMENTO ON LINE \t - \t + R$ 500,00",
                "09 de mar. 2026 LOJA XPTO (Parcela 02 de 05) \t - \t R$ 89,90",
                "Total CARTÃO 1234****5678 \t R$ 602,20",
                "-- 4 of 5 --",
                "Próxima fatura",
                "LOJA XPTO (Parcela 03 de 05) \t R$ 89,90",
                "OUTRA COMPRA \t R$ 10,00",
                "-- 5 of 5 --"
        );

        InvoiceParseResponse response = parser.parseText(text);

        assertThat(response.dueDate()).isEqualTo(LocalDate.of(2026, 9, 10));
        assertThat(response.items()).hasSize(3);

        assertThat(response.items().get(0).description()).isEqualTo("PADARIA CENTRAL");
        assertThat(response.items().get(0).entryKind()).isEqualTo(InvoiceEntryKind.DEBIT);
        assertThat(response.items().get(0).amount()).isEqualByComparingTo(new BigDecimal("12.30"));
        assertThat(response.items().get(0).transactionDate()).isEqualTo(LocalDate.of(2026, 1, 5));

        assertThat(response.items().get(1).description()).isEqualTo("PAGAMENTO ON LINE");
        assertThat(response.items().get(1).entryKind()).isEqualTo(InvoiceEntryKind.CREDIT);
        assertThat(response.items().get(1).amount()).isEqualByComparingTo(new BigDecimal("500.00"));

        assertThat(response.items().get(2).description()).isEqualTo("LOJA XPTO (Parcela 02 de 05)");

        assertThat(response.items())
                .noneMatch(item -> item.description().contains("OUTRA COMPRA"))
                .noneMatch(item -> item.description().contains("Parcela 03 de 05"));
    }

    @Test
    void returnsEmptyItemsWhenNoDespesasSection() {
        String text = String.join("\n",
                "Resumo da fatura",
                "Data de Vencimento",
                "01/01/2026",
                "Próxima fatura",
                "ALGUMA COISA \t R$ 10,00"
        );

        InvoiceParseResponse response = parser.parseText(text);

        assertThat(response.dueDate()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(response.items()).isEmpty();
    }
}
