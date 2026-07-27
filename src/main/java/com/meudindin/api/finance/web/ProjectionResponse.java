package com.meudindin.api.finance.web;

import java.math.BigDecimal;
import java.time.Instant;

public record ProjectionResponse(
        BigDecimal projectedBalance,
        Instant generatedAt
) {
}
