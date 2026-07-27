package com.meudindin.api.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.meudindin.api.finance.domain.RecurrenceFrequency;
import com.meudindin.api.finance.domain.TransactionBatchDeleteScope;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.service.TransactionService;
import com.meudindin.api.finance.web.InstallmentRequest;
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

@SpringBootTest
@AutoConfigureMockMvc
class TransactionBatchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        UserEntity user = new UserEntity();
        user.setEmail("batch-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();
    }

    @Test
    void batchSettleLiquidatesValidTransactions() throws Exception {
        long firstId = createExpense("Conta 1", LocalDate.now().plusDays(5));
        long secondId = createExpense("Conta 2", LocalDate.now().plusDays(10));
        LocalDate paymentDate = LocalDate.now();

        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode ids = payload.putArray("ids");
        ids.add(firstId);
        ids.add(secondId);
        payload.put("paymentDate", paymentDate.toString());

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded.length()").value(2))
                .andExpect(jsonPath("$.data.failures.length()").value(0));

        TransactionEntity first = transactionRepository.findByIdAndUserId(firstId, userId).orElseThrow();
        TransactionEntity second = transactionRepository.findByIdAndUserId(secondId, userId).orElseThrow();
        assertThat(first.getPaymentDate()).isEqualTo(paymentDate);
        assertThat(first.getStatus()).isEqualTo(TransactionStatus.PAGO);
        assertThat(second.getPaymentDate()).isEqualTo(paymentDate);
        assertThat(second.getStatus()).isEqualTo(TransactionStatus.PAGO);
    }

    @Test
    void batchSettleWithNullPaymentDateClearsSettlement() throws Exception {
        long transactionId = createExpense("Quitada", LocalDate.now().plusDays(5));

        ObjectNode payPayload = objectMapper.createObjectNode();
        payPayload.putArray("ids").add(transactionId);
        payPayload.put("paymentDate", LocalDate.now().toString());

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payPayload.toString())
                        .with(csrf()))
                .andExpect(status().isOk());

        ObjectNode unpayPayload = objectMapper.createObjectNode();
        unpayPayload.putArray("ids").add(transactionId);
        unpayPayload.putNull("paymentDate");

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unpayPayload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded[0]").value(transactionId))
                .andExpect(jsonPath("$.data.failures.length()").value(0));

        TransactionEntity updated = transactionRepository.findByIdAndUserId(transactionId, userId).orElseThrow();
        assertThat(updated.getPaymentDate()).isNull();
        assertThat(updated.getStatus()).isEqualTo(TransactionStatus.A_VENCER);
    }

    @Test
    void batchSettleReportsCanceledAndMissingIds() throws Exception {
        long validId = createExpense("Valida", LocalDate.now().plusDays(3));
        long canceledId = createExpense("Cancelada", LocalDate.now().plusDays(3));

        mockMvc.perform(post("/api/transactions/" + canceledId + "/cancel")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isOk());

        UserEntity other = new UserEntity();
        other.setEmail("other-" + UUID.randomUUID() + "@test.com");
        Long otherUserId = userRepository.save(other).getId();
        long otherUserTransactionId = createExpenseForUser(otherUserId, "Outro usuario", LocalDate.now().plusDays(1));

        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode ids = payload.putArray("ids");
        ids.add(validId);
        ids.add(canceledId);
        ids.add(otherUserTransactionId);
        ids.add(9_999_999L);
        payload.put("paymentDate", LocalDate.now().toString());

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded.length()").value(1))
                .andExpect(jsonPath("$.data.succeeded[0]").value(validId))
                .andExpect(jsonPath("$.data.failures.length()").value(3));

        assertThat(transactionRepository.findByIdAndUserId(otherUserTransactionId, otherUserId)).isPresent();
    }

    @Test
    void batchSettleRejectsEmptyBatchAndOverLimit() throws Exception {
        ObjectNode emptyPayload = objectMapper.createObjectNode();
        emptyPayload.putArray("ids");
        emptyPayload.putNull("paymentDate");

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emptyPayload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        ObjectNode overLimitPayload = objectMapper.createObjectNode();
        ArrayNode ids = overLimitPayload.putArray("ids");
        for (int i = 0; i < TransactionService.MAX_BATCH_ITEMS + 1; i++) {
            ids.add(i + 1L);
        }
        overLimitPayload.put("paymentDate", LocalDate.now().toString());

        mockMvc.perform(post("/api/transactions/batch/settle")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overLimitPayload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchDeleteSingleScopeRemovesTransactions() throws Exception {
        long firstId = createExpense("Avulsa 1", LocalDate.now().plusDays(2));
        long secondId = createExpense("Avulsa 2", LocalDate.now().plusDays(4));

        ObjectNode payload = batchDeletePayload(
                item(firstId, TransactionBatchDeleteScope.SINGLE),
                item(secondId, TransactionBatchDeleteScope.SINGLE)
        );

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded.length()").value(2))
                .andExpect(jsonPath("$.data.failures.length()").value(0));

        assertThat(transactionRepository.findByIdAndUserId(firstId, userId)).isEmpty();
        assertThat(transactionRepository.findByIdAndUserId(secondId, userId)).isEmpty();
    }

    @Test
    void batchDeleteRecurrenceFromHereRemovesTargetAndFuture() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 3, 15);
        createRecurringTransaction(dueDate, dueDate.plusMonths(1), dueDate.plusMonths(3));

        List<TransactionEntity> occurrences = transactionRepository.findByUserId(userId);
        assertThat(occurrences).hasSize(4);

        TransactionEntity march = occurrences.stream()
                .filter(tx -> LocalDate.of(2026, 5, 15).equals(tx.getDueDate()))
                .findFirst()
                .orElseThrow();

        ObjectNode payload = batchDeletePayload(
                item(march.getId(), TransactionBatchDeleteScope.RECURRENCE_FROM_HERE)
        );

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded[0]").value(march.getId()));

        assertThat(transactionRepository.findByUserId(userId)).hasSize(2);
    }

    @Test
    void batchDeleteInstallmentGroupRemovesAllInstallments() throws Exception {
        long groupId = createInstallmentGroup(3, "100.00", "Compra", LocalDate.now().plusDays(30));
        List<TransactionEntity> installments = transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId);
        long firstInstallmentId = installments.get(0).getId();

        ObjectNode payload = batchDeletePayload(
                item(firstInstallmentId, TransactionBatchDeleteScope.INSTALLMENT_GROUP)
        );

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded[0]").value(firstInstallmentId));

        assertThat(transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId)).isEmpty();
    }

    @Test
    void batchDeleteDeduplicatesInstallmentGroup() throws Exception {
        long groupId = createInstallmentGroup(3, "50.00", "TV", LocalDate.now().plusDays(15));
        List<TransactionEntity> installments = transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId);
        long firstId = installments.get(0).getId();
        long secondId = installments.get(1).getId();

        ObjectNode payload = batchDeletePayload(
                item(firstId, TransactionBatchDeleteScope.INSTALLMENT_GROUP),
                item(secondId, TransactionBatchDeleteScope.INSTALLMENT_GROUP)
        );

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded.length()").value(2))
                .andExpect(jsonPath("$.data.failures.length()").value(0));

        assertThat(transactionRepository.findByTransactionGroupIdAndUserId(groupId, userId)).isEmpty();
    }

    @Test
    void batchDeleteReportsIncompatibleScopeAndPartialFailures() throws Exception {
        long standaloneId = createExpense("Avulsa", LocalDate.now().plusDays(2));

        ObjectNode payload = batchDeletePayload(
                item(standaloneId, TransactionBatchDeleteScope.SINGLE),
                item(standaloneId, TransactionBatchDeleteScope.RECURRENCE_FROM_HERE),
                item(standaloneId, TransactionBatchDeleteScope.INSTALLMENT_GROUP)
        );

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.succeeded.length()").value(1))
                .andExpect(jsonPath("$.data.failures.length()").value(2));

        assertThat(transactionRepository.findByIdAndUserId(standaloneId, userId)).isEmpty();
    }

    @Test
    void batchDeleteRejectsEmptyBatchAndOverLimit() throws Exception {
        ObjectNode emptyPayload = objectMapper.createObjectNode();
        emptyPayload.putArray("items");

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emptyPayload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        ObjectNode overLimitPayload = objectMapper.createObjectNode();
        ArrayNode items = overLimitPayload.putArray("items");
        for (int i = 0; i < TransactionService.MAX_BATCH_ITEMS + 1; i++) {
            ObjectNode item = items.addObject();
            item.put("id", i + 1L);
            item.put("scope", TransactionBatchDeleteScope.SINGLE.name());
        }

        mockMvc.perform(post("/api/transactions/batch/delete")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overLimitPayload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unitUpdateStillWorksAfterBatchEndpointsAdded() throws Exception {
        long transactionId = createExpense("Unitaria", LocalDate.now().plusDays(7));

        TransactionUpsertRequest updateRequest = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("99.00"),
                "Unitaria atualizada",
                LocalDate.now(),
                LocalDate.now().plusDays(7),
                LocalDate.now(),
                null,
                null,
                null,
                null
        );

        mockMvc.perform(put("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(99.00))
                .andExpect(jsonPath("$.data.status").value("PAGO"));
    }

    private ObjectNode batchDeletePayload(ObjectNode... items) {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode array = payload.putArray("items");
        for (ObjectNode item : items) {
            array.add(item);
        }
        return payload;
    }

    private ObjectNode item(long id, TransactionBatchDeleteScope scope) {
        ObjectNode item = objectMapper.createObjectNode();
        item.put("id", id);
        item.put("scope", scope.name());
        return item;
    }

    private long createExpense(String description, LocalDate dueDate) throws Exception {
        return createExpenseForUser(userId, description, dueDate);
    }

    private long createExpenseForUser(Long ownerId, String description, LocalDate dueDate) throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("25.00"),
                description,
                LocalDate.now(),
                dueDate,
                null,
                null,
                null,
                null,
                null
        );

        MvcResult result = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private void createRecurringTransaction(LocalDate dueDate, LocalDate nextOccurrence, LocalDate endDate)
            throws Exception {
        RecurrenceRequest recurrence = new RecurrenceRequest(
                RecurrenceFrequency.MONTHLY,
                1,
                nextOccurrence,
                endDate
        );
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("40.00"),
                "Assinatura",
                dueDate,
                dueDate,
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
                .andExpect(status().isCreated());
    }

    private long createInstallmentGroup(
            int count,
            String installmentAmount,
            String description,
            LocalDate firstDueDate
    ) throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal(installmentAmount).multiply(BigDecimal.valueOf(count)),
                description,
                LocalDate.now(),
                null,
                null,
                null,
                null,
                new InstallmentRequest(count, new BigDecimal(installmentAmount), firstDueDate, null, null),
                null
        );

        MvcResult result = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("group").path("id").asLong();
    }
}
