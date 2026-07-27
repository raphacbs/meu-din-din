package com.meudindin.api.finance.web;

import java.math.BigDecimal;

public record TagAmountResponse(
        String tag,
        BigDecimal amount
) {
}
