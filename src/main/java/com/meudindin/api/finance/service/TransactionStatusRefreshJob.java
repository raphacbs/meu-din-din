package com.meudindin.api.finance.service;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.repository.TransactionRepository;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionStatusRefreshJob {

    private static final Logger log = LoggerFactory.getLogger(TransactionStatusRefreshJob.class);

    private final TransactionRepository transactionRepository;
    private final TransactionStatusCalculator statusCalculator;

    public TransactionStatusRefreshJob(
            TransactionRepository transactionRepository,
            TransactionStatusCalculator statusCalculator
    ) {
        this.transactionRepository = transactionRepository;
        this.statusCalculator = statusCalculator;
    }

    @Scheduled(cron = "${app.transaction-status-refresh.cron:0 0 1 * * *}")
    @Transactional
    public void refreshOpenTransactionStatuses() {
        LocalDate today = LocalDate.now();
        var candidates = transactionRepository.findOpenForStatusRefresh();
        int evaluated = candidates.size();
        int updated = 0;

        for (TransactionEntity entity : candidates) {
            TransactionStatus previous = entity.getStatus();
            statusCalculator.applyStatus(entity, today);
            if (entity.getStatus() != previous) {
                updated++;
            }
        }

        log.info(
                "Daily transaction status refresh completed: evaluated={}, updated={}",
                evaluated,
                updated
        );
    }
}
