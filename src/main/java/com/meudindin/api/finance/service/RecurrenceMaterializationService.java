package com.meudindin.api.finance.service;

import com.meudindin.api.finance.domain.RecurrenceRuleEntity;
import com.meudindin.api.finance.domain.RecurrenceSeriesStatus;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionGroupEntity;
import com.meudindin.api.finance.domain.TransactionTagEntity;
import com.meudindin.api.finance.repository.RecurrenceRuleRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.TransactionTagRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecurrenceMaterializationService {

    private final TransactionRepository transactionRepository;
    private final RecurrenceRuleRepository recurrenceRuleRepository;
    private final TransactionTagRepository transactionTagRepository;
    private final TransactionStatusCalculator statusCalculator;

    public RecurrenceMaterializationService(
            TransactionRepository transactionRepository,
            RecurrenceRuleRepository recurrenceRuleRepository,
            TransactionTagRepository transactionTagRepository,
            TransactionStatusCalculator statusCalculator
    ) {
        this.transactionRepository = transactionRepository;
        this.recurrenceRuleRepository = recurrenceRuleRepository;
        this.transactionTagRepository = transactionTagRepository;
        this.statusCalculator = statusCalculator;
    }

    @Transactional
    public MaterializationResult materializeMissingOccurrences(
            RecurrenceRuleEntity rule,
            TransactionGroupEntity group,
            TransactionEntity template
    ) {
        if (group.getSeriesStatus() != RecurrenceSeriesStatus.ATIVA) {
            return MaterializationResult.none();
        }

        List<String> templateTags = transactionTagRepository
                .findByTransactionIdAndUserIdOrderByTagAsc(template.getId(), template.getUser().getId())
                .stream()
                .map(TransactionTagEntity::getTag)
                .toList();

        long transactionDateOffsetDays = ChronoUnit.DAYS.between(template.getDueDate(), template.getTransactionDate());
        LocalDate occurrenceDate = rule.getNextOccurrenceDate();
        LocalDate generationUntil = rule.getGenerationUntilDate();
        int created = 0;

        while (occurrenceDate != null && !occurrenceDate.isAfter(generationUntil)) {
            if (!transactionRepository.existsByUserIdAndTransactionGroupIdAndDueDate(
                    template.getUser().getId(),
                    group.getId(),
                    occurrenceDate
            )) {
                TransactionEntity occurrence = buildOccurrence(template, group, rule, occurrenceDate, transactionDateOffsetDays);
                transactionRepository.save(occurrence);
                persistTags(occurrence, templateTags);
                created++;
            }
            occurrenceDate = RecurrenceDateCalculator.nextOccurrence(
                    occurrenceDate,
                    rule.getFrequency(),
                    rule.getIntervalCount()
            );
        }

        rule.setNextOccurrenceDate(occurrenceDate);
        recurrenceRuleRepository.save(rule);
        return new MaterializationResult(created);
    }

    private TransactionEntity buildOccurrence(
            TransactionEntity template,
            TransactionGroupEntity group,
            RecurrenceRuleEntity rule,
            LocalDate dueDate,
            long transactionDateOffsetDays
    ) {
        TransactionEntity occurrence = new TransactionEntity();
        occurrence.setUser(template.getUser());
        occurrence.setType(template.getType());
        occurrence.setAmount(template.getAmount());
        occurrence.setDescription(template.getDescription());
        occurrence.setDueDate(dueDate);
        occurrence.setTransactionDate(dueDate.plusDays(transactionDateOffsetDays));
        occurrence.setPaymentDate(null);
        occurrence.setRecurrenceRule(rule);
        occurrence.setTransactionGroup(group);
        statusCalculator.applyStatus(occurrence, LocalDate.now());
        return occurrence;
    }

    private void persistTags(TransactionEntity entity, List<String> tags) {
        for (String tag : tags) {
            TransactionTagEntity tagEntity = new TransactionTagEntity();
            tagEntity.setUser(entity.getUser());
            tagEntity.setTransaction(entity);
            tagEntity.setTag(tag);
            transactionTagRepository.save(tagEntity);
        }
    }

    public record MaterializationResult(int created) {

        public static MaterializationResult none() {
            return new MaterializationResult(0);
        }
    }
}
