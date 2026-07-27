package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = false)
public record InstallmentGroupUpdateRequest(
        @NotNull @Min(2) Integer installmentCount,
        @NotNull @DecimalMin(value = "0.01") BigDecimal installmentAmount,
        @NotNull LocalDate firstDueDate,
        String description,
        List<String> tags
) {
}
