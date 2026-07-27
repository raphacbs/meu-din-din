package com.meudindin.api.finance.service;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class TransactionStatusCalculator {

    public TransactionStatus calculate(
            Instant canceledAt,
            LocalDate paymentDate,
            LocalDate dueDate,
            LocalDate referenceDate
    ) {
        if (canceledAt != null) {
            return TransactionStatus.CANCELADA;
        }
        if (paymentDate != null) {
            LocalDate effectiveDueDate = dueDate != null ? dueDate : paymentDate;
            return paymentDate.isAfter(effectiveDueDate)
                    ? TransactionStatus.PAGO_COM_ATRASO
                    : TransactionStatus.PAGO;
        }
        LocalDate effectiveDueDate = dueDate != null ? dueDate : referenceDate;
        if (referenceDate.isAfter(effectiveDueDate)) {
            return TransactionStatus.ATRASADA;
        }
        if (referenceDate.isEqual(effectiveDueDate)) {
            return TransactionStatus.VENCE_HOJE;
        }
        return TransactionStatus.A_VENCER;
    }

    public void applyStatus(TransactionEntity entity, LocalDate referenceDate) {
        if (entity.getCanceledAt() != null) {
            entity.setStatus(TransactionStatus.CANCELADA);
            return;
        }
        entity.setStatus(calculate(
                entity.getCanceledAt(),
                entity.getPaymentDate(),
                entity.getDueDate(),
                referenceDate
        ));
    }
}
