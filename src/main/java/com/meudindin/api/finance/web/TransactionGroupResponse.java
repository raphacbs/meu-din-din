package com.meudindin.api.finance.web;

import com.meudindin.api.finance.domain.RecurrenceSeriesStatus;
import com.meudindin.api.finance.domain.TransactionGroupType;

public record TransactionGroupResponse(
        Long id,
        TransactionGroupType type,
        RecurrenceSeriesStatus seriesStatus
) {
}
