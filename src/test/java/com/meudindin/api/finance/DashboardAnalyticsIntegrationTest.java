package com.meudindin.api.finance;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionTagEntity;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.TransactionTagRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardAnalyticsIntegrationTest {

    private static final int TARGET_YEAR = 2026;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionTagRepository transactionTagRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = persistUser("analytics").getId();
    }

    @Test
    void returnsAggregatedDashboardForYearWithData() throws Exception {
        persistExpense(userId, "100.00", LocalDate.of(TARGET_YEAR, 3, 10), List.of("food"));
        persistExpense(userId, "50.00", LocalDate.of(TARGET_YEAR, 3, 20), List.of("food", "delivery"));
        persistIncome(userId, "1000.00", LocalDate.of(TARGET_YEAR, 3, 5), null);
        persistExpense(userId, "200.00", LocalDate.of(2025, 6, 1), List.of("travel"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.year").value(TARGET_YEAR))
                .andExpect(jsonPath("$.data.availableYears[0]").value(TARGET_YEAR))
                .andExpect(jsonPath("$.data.availableYears[1]").value(2025))
                .andExpect(jsonPath("$.data.monthlyTotals.length()").value(12))
                .andExpect(jsonPath("$.data.monthlyTotals[2].month").value(3))
                .andExpect(jsonPath("$.data.monthlyTotals[2].expenseTotal").value(150.00))
                .andExpect(jsonPath("$.data.monthlyTotals[2].incomeTotal").value(1000.00))
                .andExpect(jsonPath("$.data.monthlyTotals[0].expenseTotal").value(0))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals.length()").value(2))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].tag").value("delivery"))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].amount").value(50.00))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[1].tag").value("food"))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[1].amount").value(150.00))
                .andExpect(jsonPath("$.data.tagRadar.monthly[2].month").value(3))
                .andExpect(jsonPath("$.data.tagRadar.monthly[2].tags.length()").value(2))
                .andExpect(jsonPath("$.data.expensePareto.length()").value(2))
                .andExpect(jsonPath("$.data.expensePareto[0].tag").value("food"))
                .andExpect(jsonPath("$.data.expensePareto[0].amount").value(150.00))
                .andExpect(jsonPath("$.data.expensePareto[0].percent").value(75.00))
                .andExpect(jsonPath("$.data.expensePareto[0].cumulativePercent").value(75.00))
                .andExpect(jsonPath("$.data.expensePareto[1].tag").value("delivery"))
                .andExpect(jsonPath("$.data.expensePareto[1].percent").value(25.00))
                .andExpect(jsonPath("$.data.expensePareto[1].cumulativePercent").value(100.00))
                .andExpect(jsonPath("$.links.self").value("/api/analytics/dashboard?year=" + TARGET_YEAR));
    }

    @Test
    void returnsZerosForYearWithoutTransactionsWhileListingAvailableYears() throws Exception {
        persistExpense(userId, "80.00", LocalDate.of(2024, 1, 15), List.of("utilities"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", "2020")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.year").value(2020))
                .andExpect(jsonPath("$.data.availableYears.length()").value(1))
                .andExpect(jsonPath("$.data.availableYears[0]").value(2024))
                .andExpect(jsonPath("$.data.monthlyTotals.length()").value(12))
                .andExpect(jsonPath("$.data.monthlyTotals[0].expenseTotal").value(0))
                .andExpect(jsonPath("$.data.monthlyTotals[0].incomeTotal").value(0))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals.length()").value(0))
                .andExpect(jsonPath("$.data.expensePareto.length()").value(0));
    }

    @Test
    void excludesCanceledTransactionsFromAggregates() throws Exception {
        persistExpense(userId, "100.00", LocalDate.of(TARGET_YEAR, 4, 1), List.of("food"));
        TransactionEntity canceled = persistExpense(userId, "500.00", LocalDate.of(TARGET_YEAR, 4, 2), List.of("ignored"));
        canceled.setStatus(TransactionStatus.CANCELADA);
        canceled.setCanceledAt(Instant.now());
        transactionRepository.save(canceled);

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlyTotals[3].expenseTotal").value(100.00))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals.length()").value(1))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].tag").value("food"));
    }

    @Test
    void eachUserReceivesAnalyticsDerivedOnlyFromOwnTransactions() throws Exception {
        Long otherUserId = persistUser("analytics-other").getId();

        persistExpense(userId, "100.00", LocalDate.of(TARGET_YEAR, 5, 1), List.of("mine"));
        persistExpense(otherUserId, "900.00", LocalDate.of(TARGET_YEAR, 5, 1), List.of("theirs"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlyTotals[4].expenseTotal").value(100.00))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].tag").value("mine"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(otherUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlyTotals[4].expenseTotal").value(900.00))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].tag").value("theirs"));
    }

    @Test
    void multiTagExpenseContributesFullAmountToEachTag() throws Exception {
        persistExpense(userId, "120.00", LocalDate.of(TARGET_YEAR, 6, 10), List.of("alpha", "beta"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tagRadar.yearTotals.length()").value(2))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[0].amount").value(120.00))
                .andExpect(jsonPath("$.data.tagRadar.yearTotals[1].amount").value(120.00))
                .andExpect(jsonPath("$.data.expensePareto.length()").value(2))
                .andExpect(jsonPath("$.data.expensePareto[0].percent").value(50.00))
                .andExpect(jsonPath("$.data.expensePareto[1].cumulativePercent").value(100.00));
    }

    @Test
    void usesDueDateWhenPresentForEffectiveDateBucketing() throws Exception {
        persistExpense(userId, "75.00", LocalDate.of(TARGET_YEAR, 1, 1), LocalDate.of(TARGET_YEAR, 7, 15), List.of("due"));

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlyTotals[0].expenseTotal").value(0))
                .andExpect(jsonPath("$.data.monthlyTotals[6].expenseTotal").value(75.00));
    }

    @Test
    void rejectsMissingOrInvalidYear() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", "abc")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", "1999")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("year must be between 2000 and 2100"));
    }

    @Test
    void rejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")
                        .param("year", String.valueOf(TARGET_YEAR)))
                .andExpect(status().isForbidden());
    }

    private UserEntity persistUser(String prefix) {
        UserEntity user = new UserEntity();
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@test.com");
        return userRepository.save(user);
    }

    private TransactionEntity persistExpense(
            Long ownerId,
            String amount,
            LocalDate effectiveDate,
            List<String> tags
    ) {
        return persistExpense(ownerId, amount, effectiveDate, effectiveDate, tags);
    }

    private TransactionEntity persistExpense(
            Long ownerId,
            String amount,
            LocalDate transactionDate,
            LocalDate dueDate,
            List<String> tags
    ) {
        UserEntity user = userRepository.findById(ownerId).orElseThrow();
        TransactionEntity transaction = new TransactionEntity();
        transaction.setUser(user);
        transaction.setType(TransactionType.DESPESA);
        transaction.setAmount(new BigDecimal(amount));
        transaction.setTransactionDate(transactionDate);
        transaction.setDueDate(dueDate);
        transaction.setStatus(TransactionStatus.PAGO);
        TransactionEntity saved = transactionRepository.save(transaction);
        persistTags(user, saved, tags);
        return saved;
    }

    private void persistIncome(Long ownerId, String amount, LocalDate effectiveDate, LocalDate dueDate) {
        UserEntity user = userRepository.findById(ownerId).orElseThrow();
        TransactionEntity transaction = new TransactionEntity();
        transaction.setUser(user);
        transaction.setType(TransactionType.RECEITA);
        transaction.setAmount(new BigDecimal(amount));
        transaction.setTransactionDate(effectiveDate);
        transaction.setDueDate(dueDate);
        transaction.setStatus(TransactionStatus.PAGO);
        transactionRepository.save(transaction);
    }

    private void persistTags(UserEntity user, TransactionEntity transaction, List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        for (String tag : tags) {
            TransactionTagEntity tagEntity = new TransactionTagEntity();
            tagEntity.setUser(user);
            tagEntity.setTransaction(transaction);
            tagEntity.setTag(tag);
            transactionTagRepository.save(tagEntity);
        }
    }
}
