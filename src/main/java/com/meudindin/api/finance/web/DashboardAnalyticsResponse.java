package com.meudindin.api.finance.web;

import java.util.List;

public record DashboardAnalyticsResponse(
        int year,
        List<Integer> availableYears,
        List<MonthlyTotalResponse> monthlyTotals,
        TagRadarResponse tagRadar,
        List<ExpenseParetoItemResponse> expensePareto
) {
}
