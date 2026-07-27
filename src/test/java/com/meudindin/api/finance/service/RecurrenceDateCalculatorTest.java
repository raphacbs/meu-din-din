package com.meudindin.api.finance.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.meudindin.api.finance.domain.RecurrenceFrequency;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RecurrenceDateCalculatorTest {

    @Test
    void advancesDailyWeeklyAndMonthlyOccurrences() {
        LocalDate base = LocalDate.of(2026, 1, 15);

        assertThat(RecurrenceDateCalculator.nextOccurrence(base, RecurrenceFrequency.DAILY, 2))
                .isEqualTo(LocalDate.of(2026, 1, 17));
        assertThat(RecurrenceDateCalculator.nextOccurrence(base, RecurrenceFrequency.WEEKLY, 1))
                .isEqualTo(LocalDate.of(2026, 1, 22));
        assertThat(RecurrenceDateCalculator.nextOccurrence(base, RecurrenceFrequency.MONTHLY, 1))
                .isEqualTo(LocalDate.of(2026, 2, 15));
    }
}
