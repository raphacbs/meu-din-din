package com.meudindin.api.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.service.TransactionStatusCalculator;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TransactionStatusCalculatorTest {

    private final TransactionStatusCalculator calculator = new TransactionStatusCalculator();

    @Test
    void canceledHasPrecedence() {
        TransactionStatus status = calculator.calculate(
                Instant.parse("2026-06-01T10:00:00Z"),
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 6, 30)
        );
        assertThat(status).isEqualTo(TransactionStatus.CANCELADA);
    }

    @Test
    void paidOnTime() {
        assertThat(calculator.calculate(
                null,
                LocalDate.of(2026, 6, 5),
                LocalDate.of(2026, 6, 10),
                LocalDate.of(2026, 6, 30)
        )).isEqualTo(TransactionStatus.PAGO);
    }

    @Test
    void paidLate() {
        assertThat(calculator.calculate(
                null,
                LocalDate.of(2026, 6, 15),
                LocalDate.of(2026, 6, 10),
                LocalDate.of(2026, 6, 30)
        )).isEqualTo(TransactionStatus.PAGO_COM_ATRASO);
    }

    @Test
    void overdueWithoutPayment() {
        assertThat(calculator.calculate(
                null,
                null,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 30)
        )).isEqualTo(TransactionStatus.ATRASADA);
    }

    @Test
    void dueTodayWithoutPayment() {
        LocalDate today = LocalDate.of(2026, 6, 30);
        assertThat(calculator.calculate(null, null, today, today))
                .isEqualTo(TransactionStatus.VENCE_HOJE);
    }

    @Test
    void upcomingWithoutPayment() {
        assertThat(calculator.calculate(
                null,
                null,
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 6, 30)
        )).isEqualTo(TransactionStatus.A_VENCER);
    }
}
