package com.meudindin.api.finance.web;

import java.util.List;

public record MonthlyTagRadarResponse(
        int month,
        List<TagAmountResponse> tags
) {
}
