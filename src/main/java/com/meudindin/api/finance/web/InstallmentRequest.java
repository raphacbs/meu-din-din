package com.meudindin.api.finance.web;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InstallmentRequest(
        @NotNull @Min(2) Integer installmentCount,
        @NotNull @DecimalMin(value = "0.01") BigDecimal installmentAmount,
        @NotNull LocalDate firstDueDate,
        @Min(1) Integer startingInstallmentNumber,
        @Min(2) Integer originalInstallmentCount
) {
}
