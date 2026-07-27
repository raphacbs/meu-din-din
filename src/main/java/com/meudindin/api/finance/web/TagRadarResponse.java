package com.meudindin.api.finance.web;

import java.util.List;

public record TagRadarResponse(
        List<TagAmountResponse> yearTotals,
        List<MonthlyTagRadarResponse> monthly
) {
}
