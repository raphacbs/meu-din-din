package com.meudindin.api.finance;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.domain.AttachmentMetadataEntity;
import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.AttachmentMetadataRepository;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.AttachmentRequest;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TenantIsolationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AttachmentMetadataRepository attachmentMetadataRepository;

    private Long ownerUserId;
    private Long otherUserId;
    private Long ownerTransactionId;
    private Long ownerAttachmentId;

    @BeforeEach
    void setUp() {
        UserEntity owner = persistUser("owner");
        UserEntity other = persistUser("other");
        ownerUserId = owner.getId();
        otherUserId = other.getId();

        TransactionEntity transaction = new TransactionEntity();
        transaction.setUser(owner);
        transaction.setType(TransactionType.DESPESA);
        transaction.setAmount(new BigDecimal("99.99"));
        transaction.setDescription("secret-owner-description");
        transaction.setTransactionDate(LocalDate.now());
        transaction.setDueDate(LocalDate.now().plusDays(7));
        transaction.setStatus(TransactionStatus.A_VENCER);
        ownerTransactionId = transactionRepository.save(transaction).getId();

        AttachmentMetadataEntity attachment = new AttachmentMetadataEntity();
        attachment.setUser(owner);
        attachment.setTransaction(transaction);
        attachment.setFileName("secret-receipt.pdf");
        attachment.setFileUrl("https://storage.example/secret-receipt.pdf");
        attachment.setMimeType("application/pdf");
        attachment.setFileSize(1024L);
        ownerAttachmentId = attachmentMetadataRepository.save(attachment).getId();
    }

    @Test
    void crossTenantReadReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        assertCrossTenantNotFound(get("/api/transactions/" + ownerTransactionId));
    }

    @Test
    void crossTenantUpdateReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("10.00"),
                "attempted-update",
                LocalDate.now(),
                LocalDate.now().plusDays(3),
                null,
                null,
                null,
                null,
                null
        );

        assertCrossTenantNotFound(put("/api/transactions/" + ownerTransactionId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()));
    }

    @Test
    void crossTenantDeleteReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        assertCrossTenantNotFound(delete("/api/transactions/" + ownerTransactionId).with(csrf()));
    }

    @Test
    void crossTenantCancelReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        assertCrossTenantNotFound(post("/api/transactions/" + ownerTransactionId + "/cancel").with(csrf()));
    }

    @Test
    void crossTenantAttachmentReadReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        assertCrossTenantNotFound(get("/api/transactions/" + ownerTransactionId + "/attachments"));
    }

    @Test
    void crossTenantAttachmentCreateReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        AttachmentRequest request = new AttachmentRequest(
                "other-user-file.pdf",
                "https://storage.example/other-user-file.pdf",
                "application/pdf",
                2048L
        );

        assertCrossTenantNotFound(post("/api/transactions/" + ownerTransactionId + "/attachments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()));
    }

    @Test
    void crossTenantAttachmentDeleteReturnsGenericNotFoundWithoutSensitiveMetadata() throws Exception {
        assertCrossTenantNotFound(delete("/api/transactions/"
                + ownerTransactionId
                + "/attachments/"
                + ownerAttachmentId).with(csrf()));
    }

    private void assertCrossTenantNotFound(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request.cookie(JwtTokenTestHelper.accessTokenCookie(otherUserId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(content().string(not(containsString("99.99"))))
                .andExpect(content().string(not(containsString("secret-owner-description"))))
                .andExpect(content().string(not(containsString("secret-receipt.pdf"))))
                .andExpect(content().string(not(containsString("storage.example/secret-receipt.pdf"))));
    }

    private UserEntity persistUser(String prefix) {
        UserEntity user = new UserEntity();
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@test.com");
        return userRepository.save(user);
    }
}
