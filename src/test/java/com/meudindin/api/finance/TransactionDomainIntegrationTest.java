package com.meudindin.api.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.meudindin.api.finance.domain.RecurrenceFrequency;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.service.TransactionStatusRefreshJob;
import com.meudindin.api.finance.web.AttachmentRequest;
import com.meudindin.api.finance.web.AttachmentUpdateRequest;
import com.meudindin.api.finance.web.InstallmentGroupUpdateRequest;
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
class TransactionDomainIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionStatusRefreshJob statusRefreshJob;

    private Long userId;

    @BeforeEach
    void setUp() {
        UserEntity user = new UserEntity();
        user.setEmail("domain-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();
    }

    @Test
    void transactionCrudPaymentTagsCancelAndAttachmentsFlow() throws Exception {
        TransactionUpsertRequest createRequest = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("120.50"),
                "Conta de luz",
                LocalDate.now(),
                LocalDate.now().plusDays(10),
                null,
                List.of("utilities", "home"),
                null,
                null,
                null
        );

        MvcResult createResult = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("DESPESA"))
                .andExpect(jsonPath("$.data.status").value("A_VENCER"))
                .andExpect(jsonPath("$.data.tags.length()").value(2))
                .andReturn();

        long transactionId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data")
                .path("id")
                .asLong();

        mockMvc.perform(get("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(120.50));

        TransactionUpsertRequest updateRequest = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("130.00"),
                "Conta de luz atualizada",
                LocalDate.now(),
                LocalDate.now().plusDays(10),
                LocalDate.now(),
                List.of("utilities"),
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
                .andExpect(jsonPath("$.data.amount").value(130.00))
                .andExpect(jsonPath("$.data.status").value("PAGO"))
                .andExpect(jsonPath("$.data.paymentDate").exists())
                .andExpect(jsonPath("$.data.tags.length()").value(1));

        mockMvc.perform(post("/api/transactions/" + transactionId + "/cancel")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELADA"))
                .andExpect(jsonPath("$.data.canceledAt").exists());

        AttachmentRequest attachmentRequest = new AttachmentRequest(
                "conta.pdf",
                "https://storage.example/conta.pdf",
                "application/pdf",
                2048L
        );

        MvcResult attachmentResult = mockMvc.perform(post("/api/transactions/" + transactionId + "/attachments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attachmentRequest))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fileName").value("conta.pdf"))
                .andReturn();

        long attachmentId = objectMapper.readTree(attachmentResult.getResponse().getContentAsString())
                .path("data")
                .path("id")
                .asLong();

        mockMvc.perform(get("/api/transactions/" + transactionId + "/attachments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(put("/api/transactions/" + transactionId + "/attachments/" + attachmentId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AttachmentUpdateRequest("conta-renomeada.pdf")))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileName").value("conta-renomeada.pdf"));

        mockMvc.perform(delete("/api/transactions/" + transactionId + "/attachments/" + attachmentId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsStatusInPayload() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("type", "DESPESA");
        payload.put("amount", 100);
        payload.put("transactionDate", LocalDate.now().toString());
        payload.put("dueDate", LocalDate.now().plusDays(5).toString());
        payload.put("status", "PAGO");

        mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void installmentGroupCreationDeletionAndCancelBlocked() throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("300.00"),
                "Compra parcelada",
                LocalDate.now(),
                null,
                null,
                null,
                null,
                new InstallmentRequest(3, new BigDecimal("100.00"), LocalDate.now().plusDays(30), null, null),
                null
        );

        MvcResult result = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.installmentNumber").value(1))
                .andExpect(jsonPath("$.data.installmentCount").value(3))
                .andExpect(jsonPath("$.data.group.type").value("PARCELAMENTO"))
                .andReturn();

        long transactionId = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        long groupId = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("group").path("id").asLong();

        mockMvc.perform(post("/api/transactions/" + transactionId + "/cancel")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void installmentGroupListIsOrderedAndIsolatedByUser() throws Exception {
        LocalDate firstDue = LocalDate.of(2026, 8, 15);
        long groupId = createInstallmentGroup(3, "100.00", "Notebook", firstDue, List.of("tech"));

        mockMvc.perform(get("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].installmentNumber").value(1))
                .andExpect(jsonPath("$.data[1].installmentNumber").value(2))
                .andExpect(jsonPath("$.data[2].installmentNumber").value(3))
                .andExpect(jsonPath("$.data[0].dueDate").value("2026-08-15"))
                .andExpect(jsonPath("$.data[1].dueDate").value("2026-09-15"))
                .andExpect(jsonPath("$.data[2].dueDate").value("2026-10-15"));

        UserEntity other = new UserEntity();
        other.setEmail("other-" + UUID.randomUUID() + "@test.com");
        Long otherUserId = userRepository.save(other).getId();

        mockMvc.perform(get("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(otherUserId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void installmentGroupUpdateChangesAmountOnAllInstallments() throws Exception {
        LocalDate firstDue = LocalDate.of(2026, 9, 1);
        long groupId = createInstallmentGroup(3, "100.00", "TV", firstDue, null);

        InstallmentGroupUpdateRequest update = new InstallmentGroupUpdateRequest(
                3,
                new BigDecimal("150.00"),
                firstDue,
                "TV atualizada",
                List.of("eletronicos")
        );

        mockMvc.perform(put("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].amount").value(150.00))
                .andExpect(jsonPath("$.data[1].amount").value(150.00))
                .andExpect(jsonPath("$.data[2].amount").value(150.00))
                .andExpect(jsonPath("$.data[0].description").value("TV atualizada"))
                .andExpect(jsonPath("$.data[0].tags.length()").value(1))
                .andExpect(jsonPath("$.data[1].tags[0]").value("ELETRONICOS"))
                .andExpect(jsonPath("$.data[2].installmentCount").value(3));
    }

    @Test
    void installmentGroupUpdateIncreasesAndDecreasesCount() throws Exception {
        LocalDate firstDue = LocalDate.of(2026, 10, 1);
        long groupId = createInstallmentGroup(3, "80.00", "Sofá", firstDue, null);

        InstallmentGroupUpdateRequest increase = new InstallmentGroupUpdateRequest(
                5,
                new BigDecimal("80.00"),
                firstDue,
                "Sofá",
                null
        );

        mockMvc.perform(put("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(increase))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[3].installmentNumber").value(4))
                .andExpect(jsonPath("$.data[4].installmentNumber").value(5))
                .andExpect(jsonPath("$.data[4].dueDate").value("2027-02-01"))
                .andExpect(jsonPath("$.data[0].installmentCount").value(5));

        InstallmentGroupUpdateRequest decrease = new InstallmentGroupUpdateRequest(
                2,
                new BigDecimal("80.00"),
                firstDue,
                "Sofá",
                null
        );

        mockMvc.perform(put("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(decrease))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].installmentCount").value(2))
                .andExpect(jsonPath("$.data[1].installmentNumber").value(2));
    }

    @Test
    void installmentGroupUpdateRejectsDecreaseWhenLastInstallmentIsLiquidated() throws Exception {
        LocalDate firstDue = LocalDate.of(2026, 11, 1);
        long groupId = createInstallmentGroup(3, "90.00", "Geladeira", firstDue, null);

        MvcResult listResult = mockMvc.perform(get("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andReturn();

        long lastInstallmentId = objectMapper.readTree(listResult.getResponse().getContentAsString())
                .path("data").get(2).path("id").asLong();

        TransactionEntity last = transactionRepository.findByIdAndUserId(lastInstallmentId, userId).orElseThrow();
        last.setPaymentDate(LocalDate.now());
        last.setStatus(TransactionStatus.PAGO);
        transactionRepository.save(last);

        InstallmentGroupUpdateRequest decrease = new InstallmentGroupUpdateRequest(
                2,
                new BigDecimal("90.00"),
                firstDue,
                "Geladeira",
                null
        );

        mockMvc.perform(put("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(decrease))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    void installmentGroupUpdateRecalculatesDueDatesFromFirstDueDate() throws Exception {
        LocalDate originalFirstDue = LocalDate.of(2026, 7, 10);
        long groupId = createInstallmentGroup(3, "70.00", "Curso", originalFirstDue, null);

        LocalDate newFirstDue = LocalDate.of(2026, 12, 20);
        InstallmentGroupUpdateRequest update = new InstallmentGroupUpdateRequest(
                3,
                new BigDecimal("70.00"),
                newFirstDue,
                "Curso",
                null
        );

        mockMvc.perform(put("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.data[1].dueDate").value("2027-01-20"))
                .andExpect(jsonPath("$.data[2].dueDate").value("2027-02-20"));
    }

    @Test
    void installmentUpdateOnSingleTransactionStillRejectedAndNonParcelGroupFails() throws Exception {
        LocalDate firstDue = LocalDate.of(2026, 8, 1);
        long groupId = createInstallmentGroup(2, "50.00", "Parcelado", firstDue, null);

        MvcResult listResult = mockMvc.perform(get("/api/transactions/groups/" + groupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andReturn();

        long firstId = objectMapper.readTree(listResult.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("type", "DESPESA");
        payload.put("amount", 50);
        payload.put("description", "Parcelado");
        payload.put("transactionDate", LocalDate.now().toString());
        payload.put("dueDate", firstDue.toString());
        ObjectNode installment = payload.putObject("installment");
        installment.put("installmentCount", 3);
        installment.put("installmentAmount", 50);
        installment.put("firstDueDate", firstDue.toString());

        mockMvc.perform(put("/api/transactions/" + firstId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        RecurrenceRequest recurrence = new RecurrenceRequest(
                RecurrenceFrequency.MONTHLY,
                1,
                LocalDate.now().plusMonths(1),
                null
        );
        TransactionUpsertRequest recurrenceRequest = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("25.00"),
                "Assinatura",
                LocalDate.now(),
                LocalDate.now().plusDays(5),
                null,
                null,
                recurrence,
                null,
                null
        );

        MvcResult recurrenceResult = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recurrenceRequest))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();

        long recurrenceGroupId = objectMapper.readTree(recurrenceResult.getResponse().getContentAsString())
                .path("data").path("group").path("id").asLong();

        mockMvc.perform(get("/api/transactions/groups/" + recurrenceGroupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isBadRequest());

        InstallmentGroupUpdateRequest update = new InstallmentGroupUpdateRequest(
                3,
                new BigDecimal("25.00"),
                LocalDate.now().plusDays(5),
                "Assinatura",
                null
        );

        mockMvc.perform(put("/api/transactions/groups/" + recurrenceGroupId + "/installments")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    private long createInstallmentGroup(
            int count,
            String installmentAmount,
            String description,
            LocalDate firstDueDate,
            List<String> tags
    ) throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal(installmentAmount).multiply(BigDecimal.valueOf(count)),
                description,
                LocalDate.now(),
                null,
                null,
                tags,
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

    @Test
    void recurrenceSeriesCanBeDeactivatedWithoutChangingExistingTransactions() throws Exception {
        RecurrenceRequest recurrence = new RecurrenceRequest(
                RecurrenceFrequency.MONTHLY,
                1,
                LocalDate.now().plusMonths(1),
                null
        );
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("50.00"),
                "Assinatura",
                LocalDate.now(),
                LocalDate.now().plusDays(5),
                null,
                null,
                recurrence,
                null,
                null
        );

        MvcResult result = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.group.type").value("RECORRENCIA"))
                .andExpect(jsonPath("$.data.group.seriesStatus").value("ATIVA"))
                .andReturn();

        long transactionId = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        long groupId = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("group").path("id").asLong();

        mockMvc.perform(post("/api/transactions/groups/" + groupId + "/recurrence/deactivate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seriesStatus").value("INATIVA"));

        TransactionEntity persisted = transactionRepository.findByIdAndUserId(transactionId, userId).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(persisted.getStatus()).isNotEqualTo(TransactionStatus.CANCELADA);
    }

    @Test
    void extractIncludesTransactionWhenDueDateIsInRangeEvenIfTransactionDateIsOutside() throws Exception {
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("80.00"),
                "Vence em junho",
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 6, 15),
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

        mockMvc.perform(get("/api/transactions/extract")
                        .header("X-From-Date", from.toString())
                        .header("X-To-Date", to.toString())
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + transactionId + ")]").exists());
    }

    @Test
    void extractExcludesTransactionWhenDueDateIsOutsideEvenIfTransactionDateIsInside() throws Exception {
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("90.00"),
                "Vence em julho",
                LocalDate.of(2026, 6, 10),
                LocalDate.of(2026, 7, 15),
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

        mockMvc.perform(get("/api/transactions/extract")
                        .header("X-From-Date", from.toString())
                        .header("X-To-Date", to.toString())
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + transactionId + ")]").doesNotExist());
    }

    @Test
    void extractIncludesTransactionWithoutDueDateWhenTransactionDateIsInRange() throws Exception {
        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.RECEITA,
                new BigDecimal("1000.00"),
                "Salario sem vencimento",
                LocalDate.of(2026, 6, 5),
                null,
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

        mockMvc.perform(get("/api/transactions/extract")
                        .header("X-From-Date", from.toString())
                        .header("X-To-Date", to.toString())
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + transactionId + ")]").exists());
    }

    @Test
    void clearingPaymentDateRecalculatesPendingStatus() throws Exception {
        LocalDate dueDate = LocalDate.now().plusDays(5);
        TransactionUpsertRequest createRequest = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("40.00"),
                "Quitada depois desfeita",
                LocalDate.now(),
                dueDate,
                LocalDate.now(),
                null,
                null,
                null,
                null
        );

        MvcResult createResult = mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PAGO"))
                .andReturn();

        long transactionId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("type", "DESPESA");
        payload.put("amount", 40.00);
        payload.put("description", "Quitada depois desfeita");
        payload.put("transactionDate", LocalDate.now().toString());
        payload.put("dueDate", dueDate.toString());
        payload.putNull("paymentDate");

        mockMvc.perform(put("/api/transactions/" + transactionId)
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentDate").doesNotExist())
                .andExpect(jsonPath("$.data.status").value("A_VENCER"));
    }

    @Test
    void dailyStatusRefreshUpdatesOpenTransactions() {
        TransactionEntity overdue = new TransactionEntity();
        overdue.setUser(userRepository.findById(userId).orElseThrow());
        overdue.setType(TransactionType.DESPESA);
        overdue.setAmount(new BigDecimal("10.00"));
        overdue.setTransactionDate(LocalDate.now().minusDays(10));
        overdue.setDueDate(LocalDate.now().minusDays(1));
        overdue.setStatus(TransactionStatus.A_VENCER);
        transactionRepository.save(overdue);

        statusRefreshJob.refreshOpenTransactionStatuses();

        TransactionEntity updated = transactionRepository.findById(overdue.getId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(updated.getStatus()).isEqualTo(TransactionStatus.ATRASADA);
    }
}
