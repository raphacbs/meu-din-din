package com.meudindin.api.finance.web;

import com.meudindin.api.finance.domain.RecurrenceFrequency;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record RecurrenceRequest(
        @NotNull RecurrenceFrequency frequency,
        @NotNull @Min(1) Integer intervalCount,
        @NotNull LocalDate nextOccurrenceDate,
        LocalDate endDate
) {
}
