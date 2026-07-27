package com.meudindin.api.finance.web;

import java.math.BigDecimal;

public record ExpenseParetoItemResponse(
        String tag,
        BigDecimal amount,
        BigDecimal percent,
        BigDecimal cumulativePercent
) {
}
