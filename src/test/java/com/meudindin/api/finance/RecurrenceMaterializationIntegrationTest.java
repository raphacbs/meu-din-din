package com.meudindin.api.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.domain.RecurrenceFrequency;
import com.meudindin.api.finance.domain.RecurrenceRuleEntity;
import com.meudindin.api.finance.domain.RecurrenceSeriesStatus;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.RecurrenceRuleRepository;
import com.meudindin.api.finance.repository.TransactionGroupRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.service.RecurrenceMaterializationJob;
import com.meudindin.api.finance.web.RecurrenceRequest;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class RecurrenceMaterializationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private RecurrenceRuleRepository recurrenceRuleRepository;

    @Autowired
    private TransactionGroupRepository transactionGroupRepository;

    @Autowired
    private RecurrenceMaterializationJob materializationJob;

    private Long userId;

    @BeforeEach
    void setUp() {
        UserEntity user = new UserEntity();
        user.setEmail("recurrence-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();
    }

    @Test
    void recurringCreationWithInclusiveEndDateMaterializesFinalOccurrence() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 4, 15);

        createRecurringTransaction(
                TransactionType.DESPESA,
                dueDate,
                dueDate.plusMonths(1),
                endDate,
                List.of("subscription")
        );

        List<TransactionEntity> occurrences = transactionRepository.findByUserId(userId);
        assertThat(occurrences).hasSize(4);
        assertThat(occurrences.stream().map(TransactionEntity::getDueDate).toList())
                .containsExactlyInAnyOrder(
                        dueDate,
                        LocalDate.of(2026, 2, 15),
                        LocalDate.of(2026, 3, 15),
                        endDate
                );
    }

    @Test
    void recurringCreationWithoutEndDateMaterializesUntilOneYearAfterDueDate() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);

        createRecurringTransaction(
                TransactionType.DESPESA,
                dueDate,
                dueDate.plusMonths(1),
                null,
                null
        );

        List<TransactionEntity> occurrences = transactionRepository.findByUserId(userId);
        assertThat(occurrences).hasSize(13);
        assertThat(occurrences.stream().map(TransactionEntity::getDueDate).toList())
                .contains(LocalDate.of(2027, 1, 15));
    }

    @Test
    void rejectsRecurringTransactionWithoutDueDate() throws Exception {
        RecurrenceRequest recurrence = new RecurrenceRequest(
                RecurrenceFrequency.MONTHLY,
                1,
                LocalDate.now().plusMonths(1),
                null
        );

        rejectMissingDueDate(TransactionType.DESPESA, recurrence);
        rejectMissingDueDate(TransactionType.RECEITA, recurrence);
    }

    @Test
    @Transactional
    void updatesNextOccurrenceDateAfterInitialMaterialization() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 3, 15);

        MvcResult result = createRecurringTransaction(
                TransactionType.DESPESA,
                dueDate,
                dueDate.plusMonths(1),
                endDate,
                null
        );

        long groupId = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("group").path("id").asLong();

        RecurrenceRuleEntity rule = transactionGroupRepository.findByIdAndUserId(groupId, userId)
                .orElseThrow()
                .getRecurrenceRule();

        assertThat(rule.getNextOccurrenceDate()).isEqualTo(LocalDate.of(2026, 4, 15));
    }

    @Test
    void dailyJobCreatesMissingOccurrencesForActiveSeries() {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 6, 15);

        persistRecurringSeries(dueDate, endDate, RecurrenceSeriesStatus.ATIVA, dueDate.plusMonths(1));

        materializationJob.materializePendingRecurrences();

        List<TransactionEntity> occurrences = transactionRepository.findByUserId(userId);
        assertThat(occurrences).hasSize(6);
    }

    @Test
    void dailyJobDoesNotCreateOccurrencesForInactiveSeries() {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 6, 15);

        persistRecurringSeries(dueDate, endDate, RecurrenceSeriesStatus.INATIVA, dueDate.plusMonths(2));

        materializationJob.materializePendingRecurrences();

        List<TransactionEntity> occurrences = transactionRepository.findByUserId(userId);
        assertThat(occurrences).hasSize(1);
    }

    @Test
    void materializationIsIdempotentForSameGroupAndDueDate() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 3, 15);

        createRecurringTransaction(
                TransactionType.DESPESA,
                dueDate,
                dueDate.plusMonths(1),
                endDate,
                null
        );

        materializationJob.materializePendingRecurrences();
        materializationJob.materializePendingRecurrences();

        assertThat(transactionRepository.findByUserId(userId)).hasSize(3);
    }

    @Test
    void projectionIncludesMaterializedRecurrencesWithoutDoubleCounting() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 3, 15);

        createRecurringTransaction(
                TransactionType.RECEITA,
                dueDate,
                dueDate.plusMonths(1),
                endDate,
                null
        );

        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.data.projectedBalance").value(150.00));
    }

    @Test
    void deleteRecurrenceFromHereRemovesTargetAndFutureAndDoesNotRematerialize() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 1, 15);
        LocalDate endDate = LocalDate.of(2026, 4, 15);

        createRecurringTransaction(
                TransactionType.DESPESA,
                dueDate,
                dueDate.plusMonths(1),
                endDate,
                null
        );

        List<TransactionEntity> before = transactionRepository.findByUserId(userId);
        assertThat(before).hasSize(4);

        TransactionEntity march = before.stream()
                .filter(tx -> LocalDate.of(2026, 3, 15).equals(tx.getDueDate()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(delete("/api/transactions/" + march.getId() + "/recurrence/from-here")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        List<TransactionEntity> after = transactionRepository.findByUserId(userId);
        assertThat(after).hasSize(2);
        assertThat(after.stream().map(TransactionEntity::getDueDate).toList())
                .containsExactlyInAnyOrder(dueDate, LocalDate.of(2026, 2, 15));

        materializationJob.materializePendingRecurrences();

        List<TransactionEntity> afterJob = transactionRepository.findByUserId(userId);
        assertThat(afterJob).hasSize(2);
        assertThat(afterJob.stream().map(TransactionEntity::getDueDate).toList())
                .doesNotContain(LocalDate.of(2026, 3, 15), endDate);
    }

    @Test
    void deleteRecurrenceFromHereRejectsNonRecurringTransaction() throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("10.00"),
                "Avulsa",
                LocalDate.now(),
                LocalDate.now().plusDays(3),
                null,
                null,
                null,
                null,
                null
        );

        MvcResult createResult = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        long transactionId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(delete("/api/transactions/" + transactionId + "/recurrence/from-here")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    private MvcResult createRecurringTransaction(
            TransactionType type,
            LocalDate dueDate,
            LocalDate nextOccurrenceDate,
            LocalDate endDate,
            List<String> tags
    ) throws Exception {
        RecurrenceRequest recurrence = new RecurrenceRequest(
                RecurrenceFrequency.MONTHLY,
                1,
                nextOccurrenceDate,
                endDate
        );
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                type,
                new BigDecimal("50.00"),
                "Assinatura",
                dueDate.minusDays(5),
                dueDate,
                null,
                tags,
                recurrence,
                null,
                null
        );

        return mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private void rejectMissingDueDate(TransactionType type, RecurrenceRequest recurrence) throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                type,
                new BigDecimal("50.00"),
                "Assinatura",
                LocalDate.now(),
                null,
                null,
                null,
                recurrence,
                null,
                null
        );

        mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    private void persistRecurringSeries(
            LocalDate dueDate,
            LocalDate endDate,
            RecurrenceSeriesStatus status,
            LocalDate nextOccurrenceDate
    ) {
        UserEntity user = userRepository.findById(userId).orElseThrow();

        RecurrenceRuleEntity rule = new RecurrenceRuleEntity();
        rule.setUser(user);
        rule.setFrequency(RecurrenceFrequency.MONTHLY);
        rule.setIntervalCount(1);
        rule.setEndDate(endDate);
        rule.setGenerationUntilDate(endDate);
        rule.setNextOccurrenceDate(nextOccurrenceDate);
        rule = recurrenceRuleRepository.save(rule);

        com.meudindin.api.finance.domain.TransactionGroupEntity group =
                new com.meudindin.api.finance.domain.TransactionGroupEntity();
        group.setUser(user);
        group.setType(com.meudindin.api.finance.domain.TransactionGroupType.RECORRENCIA);
        group.setSeriesStatus(status);
        group.setRecurrenceRule(rule);
        group = transactionGroupRepository.save(group);

        TransactionEntity initial = new TransactionEntity();
        initial.setUser(user);
        initial.setType(TransactionType.DESPESA);
        initial.setAmount(new BigDecimal("50.00"));
        initial.setDescription("Assinatura");
        initial.setTransactionDate(dueDate.minusDays(5));
        initial.setDueDate(dueDate);
        initial.setStatus(com.meudindin.api.finance.domain.TransactionStatus.A_VENCER);
        initial.setRecurrenceRule(rule);
        initial.setTransactionGroup(group);
        transactionRepository.save(initial);
    }
}
