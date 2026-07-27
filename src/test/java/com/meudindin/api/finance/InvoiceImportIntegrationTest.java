package com.meudindin.api.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class InvoiceImportIntegrationTest {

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
        user.setEmail("import-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();
    }

    private MockMultipartFile modeloPdf(String field) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("modelo-fatura-inter.pdf")) {
            return new MockMultipartFile(field, "fatura.pdf", MediaType.APPLICATION_PDF_VALUE, in.readAllBytes());
        }
    }

    @Test
    void parseReturnsEntriesForInterInvoice() throws Exception {
        mockMvc.perform(multipart("/api/transactions/import/parse")
                        .file(modeloPdf("file"))
                        .param("bank", "INTER")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dueDate").value("2026-07-01"))
                .andExpect(jsonPath("$.data.items[0].description").value("99Food *99Food"))
                .andExpect(jsonPath("$.data.items[0].amount").value(38.22))
                .andExpect(jsonPath("$.data.items[0].transactionDate").value("2026-05-22"))
                .andExpect(jsonPath("$.data.items[0].dueDate").value("2026-07-01"))
                .andExpect(jsonPath("$.data.items[0].type").value("DESPESA"))
                .andExpect(jsonPath("$.data.items[0].entryKind").value("DEBIT"))
                .andExpect(jsonPath("$.data.items[0].sourceIndex").value(0));
    }

    @Test
    void parseRejectsUnsupportedBank() throws Exception {
        mockMvc.perform(multipart("/api/transactions/import/parse")
                        .file(modeloPdf("file"))
                        .param("bank", "NUBANK")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parseRejectsInvalidPdf() throws Exception {
        MockMultipartFile bogus = new MockMultipartFile(
                "file", "fatura.pdf", MediaType.APPLICATION_PDF_VALUE, "not a real pdf".getBytes()
        );

        mockMvc.perform(multipart("/api/transactions/import/parse")
                        .file(bogus)
                        .param("bank", "INTER")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parseRequiresAuthentication() throws Exception {
        mockMvc.perform(multipart("/api/transactions/import/parse")
                        .file(modeloPdf("file"))
                        .param("bank", "INTER")
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void batchCreatesAllValidItemsInUserScope() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode item1 = items.addObject();
        item1.put("description", "99Food *99Food");
        item1.put("amount", 38.22);
        item1.put("transactionDate", "2026-05-22");
        item1.put("dueDate", "2026-07-01");
        item1.put("type", "DESPESA");
        ObjectNode item2 = items.addObject();
        item2.put("description", "DROGASIL 3074");
        item2.put("amount", 364.70);
        item2.put("transactionDate", "2026-06-11");
        item2.put("dueDate", "2026-07-01");
        item2.putArray("tags").add("saude");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created.length()").value(2))
                .andExpect(jsonPath("$.data.failures.length()").value(0))
                .andExpect(jsonPath("$.data.created[0].status").exists());

        UserEntity other = new UserEntity();
        other.setEmail("other-" + UUID.randomUUID() + "@test.com");
        Long otherUserId = userRepository.save(other).getId();

        org.assertj.core.api.Assertions.assertThat(
                transactionRepository.findByUserIdOrderByTransactionDateDesc(userId)
        ).hasSize(2);
        org.assertj.core.api.Assertions.assertThat(
                transactionRepository.findByUserIdOrderByTransactionDateDesc(otherUserId)
        ).isEmpty();
    }

    @Test
    void batchReportsFailuresBestEffort() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode valid = items.addObject();
        valid.put("description", "Compra valida");
        valid.put("amount", 10.00);
        valid.put("transactionDate", "2026-05-22");
        valid.put("dueDate", "2026-07-01");
        // Missing dueDate for a DESPESA -> should fail validation in TransactionService.create
        ObjectNode invalid = items.addObject();
        invalid.put("description", "Sem vencimento");
        invalid.put("amount", 20.00);
        invalid.put("transactionDate", "2026-05-23");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created.length()").value(1))
                .andExpect(jsonPath("$.data.failures.length()").value(1))
                .andExpect(jsonPath("$.data.failures[0].index").value(1))
                .andExpect(jsonPath("$.data.failures[0].message").exists());
    }

    @Test
    void batchRejectsEmptyItems() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.putArray("items");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchRejectsClientSuppliedStatus() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode item = items.addObject();
        item.put("description", "Com status");
        item.put("amount", 15.00);
        item.put("transactionDate", "2026-05-22");
        item.put("dueDate", "2026-07-01");
        item.put("status", "PAGO");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchRequiresAuthentication() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode item = items.addObject();
        item.put("description", "X");
        item.put("amount", 15.00);
        item.put("transactionDate", "2026-05-22");
        item.put("dueDate", "2026-07-01");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void batchCreatesRemainingInstallmentsFromImportItem() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode item = items.addObject();
        item.put("description", "LOJA XYZ (Parcela 05 de 10)");
        item.put("amount", 100.00);
        item.put("transactionDate", "2026-05-22");
        item.put("dueDate", "2026-07-01");
        item.put("type", "DESPESA");
        item.putArray("tags").add("cartao");
        ObjectNode installment = item.putObject("installment");
        installment.put("installmentCount", 6);
        installment.put("installmentAmount", 100.00);
        installment.put("firstDueDate", "2026-07-01");
        installment.put("startingInstallmentNumber", 5);
        installment.put("originalInstallmentCount", 10);

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created.length()").value(1))
                .andExpect(jsonPath("$.data.failures.length()").value(0))
                .andExpect(jsonPath("$.data.created[0].installmentNumber").value(5))
                .andExpect(jsonPath("$.data.created[0].installmentCount").value(10));

        org.assertj.core.api.Assertions.assertThat(
                transactionRepository.findByUserIdOrderByTransactionDateDesc(userId)
        ).hasSize(6);
    }

    @Test
    void batchRejectsInstallmentAndRecurrenceTogether() throws Exception {
        ObjectNode payload = objectMapper.createObjectNode();
        ArrayNode items = payload.putArray("items");
        ObjectNode item = items.addObject();
        item.put("description", "Conflito");
        item.put("amount", 50.00);
        item.put("transactionDate", "2026-05-22");
        item.put("dueDate", "2026-07-01");
        ObjectNode installment = item.putObject("installment");
        installment.put("installmentCount", 2);
        installment.put("installmentAmount", 50.00);
        installment.put("firstDueDate", "2026-07-01");
        ObjectNode recurrence = item.putObject("recurrence");
        recurrence.put("frequency", "MONTHLY");
        recurrence.put("intervalCount", 1);
        recurrence.put("nextOccurrenceDate", "2026-08-01");

        mockMvc.perform(post("/api/transactions/import/batch")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.toString())
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }
}
