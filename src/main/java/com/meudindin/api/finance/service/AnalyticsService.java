package com.meudindin.api.finance.service;

import com.meudindin.api.common.ValidationException;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionTagEntity;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.TransactionTagRepository;
import com.meudindin.api.finance.web.DashboardAnalyticsResponse;
import com.meudindin.api.finance.web.ExpenseParetoItemResponse;
import com.meudindin.api.finance.web.MonthlyTagRadarResponse;
import com.meudindin.api.finance.web.MonthlyTotalResponse;
import com.meudindin.api.finance.web.TagAmountResponse;
import com.meudindin.api.finance.web.TagRadarResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    static final int MIN_YEAR = 2000;
    static final int MAX_YEAR = 2100;

    private final TransactionRepository transactionRepository;
    private final TransactionTagRepository transactionTagRepository;

    public AnalyticsService(
            TransactionRepository transactionRepository,
            TransactionTagRepository transactionTagRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.transactionTagRepository = transactionTagRepository;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getDashboard(Long userId, Integer year) {
        int validatedYear = validateYear(year);
        LocalDate from = LocalDate.of(validatedYear, 1, 1);
        LocalDate to = LocalDate.of(validatedYear, 12, 31);

        List<TransactionEntity> transactions = transactionRepository
                .findActiveForUserInEffectiveDateRange(userId, from, to);
        List<Integer> availableYears = transactionRepository.findDistinctEffectiveYearsForUser(userId)
                .stream()
                .sorted(Comparator.reverseOrder())
                .toList();

        Map<Long, List<String>> tagsByTransactionId = loadTagsByTransactionId(userId, transactions);

        BigDecimal[] expenseByMonth = new BigDecimal[12];
        BigDecimal[] incomeByMonth = new BigDecimal[12];
        for (int i = 0; i < 12; i++) {
            expenseByMonth[i] = BigDecimal.ZERO;
            incomeByMonth[i] = BigDecimal.ZERO;
        }

        Map<String, BigDecimal> yearTagTotals = new HashMap<>();
        Map<Integer, Map<String, BigDecimal>> monthlyTagTotals = new HashMap<>();
        for (int month = 1; month <= 12; month++) {
            monthlyTagTotals.put(month, new HashMap<>());
        }

        for (TransactionEntity transaction : transactions) {
            if (transaction.getStatus() == TransactionStatus.CANCELADA) {
                continue;
            }

            LocalDate effectiveDate = effectiveDate(transaction);
            int month = effectiveDate.getMonthValue();
            BigDecimal amount = transaction.getAmount();

            if (transaction.getType() == TransactionType.DESPESA) {
                expenseByMonth[month - 1] = expenseByMonth[month - 1].add(amount);
                List<String> tags = tagsByTransactionId.getOrDefault(transaction.getId(), List.of());
                for (String tag : tags) {
                    yearTagTotals.merge(tag, amount, BigDecimal::add);
                    monthlyTagTotals.get(month).merge(tag, amount, BigDecimal::add);
                }
            } else if (transaction.getType() == TransactionType.RECEITA) {
                incomeByMonth[month - 1] = incomeByMonth[month - 1].add(amount);
            }
        }

        List<MonthlyTotalResponse> monthlyTotals = IntStream.rangeClosed(1, 12)
                .mapToObj(month -> new MonthlyTotalResponse(
                        month,
                        expenseByMonth[month - 1],
                        incomeByMonth[month - 1]
                ))
                .toList();

        List<TagAmountResponse> yearTotals = yearTagTotals.entrySet().stream()
                .map(entry -> new TagAmountResponse(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(TagAmountResponse::tag))
                .toList();

        List<MonthlyTagRadarResponse> monthlyRadar = IntStream.rangeClosed(1, 12)
                .mapToObj(month -> {
                    List<TagAmountResponse> tags = monthlyTagTotals.get(month).entrySet().stream()
                            .map(entry -> new TagAmountResponse(entry.getKey(), entry.getValue()))
                            .sorted(Comparator.comparing(TagAmountResponse::tag))
                            .toList();
                    return new MonthlyTagRadarResponse(month, tags);
                })
                .toList();

        return new DashboardAnalyticsResponse(
                validatedYear,
                availableYears,
                monthlyTotals,
                new TagRadarResponse(yearTotals, monthlyRadar),
                buildExpensePareto(yearTagTotals)
        );
    }

    static int validateYear(Integer year) {
        if (year == null) {
            throw new ValidationException("year is required");
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new ValidationException("year must be between 2000 and 2100");
        }
        return year;
    }

    private static LocalDate effectiveDate(TransactionEntity transaction) {
        return transaction.getDueDate() != null ? transaction.getDueDate() : transaction.getTransactionDate();
    }

    private Map<Long, List<String>> loadTagsByTransactionId(Long userId, List<TransactionEntity> transactions) {
        if (transactions.isEmpty()) {
            return Map.of();
        }
        List<Long> transactionIds = transactions.stream().map(TransactionEntity::getId).toList();
        return transactionTagRepository.findByUserIdAndTransactionIdIn(userId, transactionIds).stream()
                .collect(Collectors.groupingBy(
                        tag -> tag.getTransaction().getId(),
                        Collectors.mapping(TransactionTagEntity::getTag, Collectors.toList())
                ));
    }

    private static List<ExpenseParetoItemResponse> buildExpensePareto(Map<String, BigDecimal> yearTagTotals) {
        if (yearTagTotals.isEmpty()) {
            return List.of();
        }

        BigDecimal total = yearTagTotals.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Map.Entry<String, BigDecimal>> sorted = yearTagTotals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .toList();

        BigDecimal cumulative = BigDecimal.ZERO;
        List<ExpenseParetoItemResponse> pareto = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : sorted) {
            BigDecimal amount = entry.getValue();
            BigDecimal percent = toPercent(amount, total);
            cumulative = cumulative.add(amount);
            pareto.add(new ExpenseParetoItemResponse(
                    entry.getKey(),
                    amount,
                    percent,
                    toPercent(cumulative, total)
            ));
        }
        return pareto;
    }

    private static BigDecimal toPercent(BigDecimal part, BigDecimal total) {
        if (total.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP);
    }
}
