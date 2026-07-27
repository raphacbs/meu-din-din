package com.meudindin.api.finance.web;

import java.math.BigDecimal;

public record MonthlyTotalResponse(
        int month,
        BigDecimal expenseTotal,
        BigDecimal incomeTotal
) {
}
