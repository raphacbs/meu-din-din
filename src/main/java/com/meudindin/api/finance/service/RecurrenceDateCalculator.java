package com.meudindin.api.finance.service;

import com.meudindin.api.finance.domain.RecurrenceFrequency;
import java.time.LocalDate;

public final class RecurrenceDateCalculator {

    private RecurrenceDateCalculator() {
    }

    public static LocalDate nextOccurrence(LocalDate current, RecurrenceFrequency frequency, int intervalCount) {
        return switch (frequency) {
            case DAILY -> current.plusDays(intervalCount);
            case WEEKLY -> current.plusWeeks(intervalCount);
            case MONTHLY -> current.plusMonths(intervalCount);
        };
    }
}
