package com.meudindin.api.finance.service;

import com.meudindin.api.finance.domain.RecurrenceRuleEntity;
import com.meudindin.api.finance.domain.RecurrenceSeriesStatus;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionGroupEntity;
import com.meudindin.api.finance.repository.RecurrenceRuleRepository;
import com.meudindin.api.finance.repository.TransactionGroupRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class RecurrenceMaterializationJob {

    private static final Logger log = LoggerFactory.getLogger(RecurrenceMaterializationJob.class);

    private final RecurrenceRuleRepository recurrenceRuleRepository;
    private final TransactionGroupRepository transactionGroupRepository;
    private final TransactionRepository transactionRepository;
    private final RecurrenceMaterializationService materializationService;

    public RecurrenceMaterializationJob(
            RecurrenceRuleRepository recurrenceRuleRepository,
            TransactionGroupRepository transactionGroupRepository,
            TransactionRepository transactionRepository,
            RecurrenceMaterializationService materializationService
    ) {
        this.recurrenceRuleRepository = recurrenceRuleRepository;
        this.transactionGroupRepository = transactionGroupRepository;
        this.transactionRepository = transactionRepository;
        this.materializationService = materializationService;
    }

    @Scheduled(cron = "${app.recurrence-materialization.cron:0 0 2 * * *}")
    public void materializePendingRecurrences() {
        List<RecurrenceRuleEntity> rules = recurrenceRuleRepository.findActiveWithPendingOccurrences();
        int seriesEvaluated = rules.size();
        int occurrencesCreated = 0;

        for (RecurrenceRuleEntity rule : rules) {
            TransactionGroupEntity group = transactionGroupRepository
                    .findByRecurrenceRuleIdAndUserId(rule.getId(), rule.getUser().getId())
                    .orElse(null);
            if (group == null || group.getSeriesStatus() != RecurrenceSeriesStatus.ATIVA) {
                continue;
            }

            TransactionEntity template = transactionRepository
                    .findFirstByUserIdAndRecurrenceRuleIdOrderByDueDateAsc(rule.getUser().getId(), rule.getId())
                    .orElse(null);
            if (template == null) {
                continue;
            }

            RecurrenceMaterializationService.MaterializationResult result =
                    materializationService.materializeMissingOccurrences(rule, group, template);
            occurrencesCreated += result.created();
        }

        log.info(
                "Daily recurrence materialization completed: seriesEvaluated={}, occurrencesCreated={}",
                seriesEvaluated,
                occurrencesCreated
        );
    }
}
