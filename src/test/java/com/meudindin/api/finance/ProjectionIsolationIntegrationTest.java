package com.meudindin.api.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.meudindin.api.finance.domain.TransactionEntity;
import com.meudindin.api.finance.domain.TransactionStatus;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.TransactionRepository;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProjectionIsolationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private Long firstUserId;
    private Long secondUserId;

    @BeforeEach
    void setUp() {
        firstUserId = persistUser("projection-a").getId();
        secondUserId = persistUser("projection-b").getId();

        persistTransaction(firstUserId, TransactionType.RECEITA, new BigDecimal("1000.00"), null);
        persistTransaction(secondUserId, TransactionType.DESPESA, new BigDecimal("500.00"), LocalDate.now().plusDays(5));
    }

    @Test
    void eachUserReceivesProjectionDerivedOnlyFromOwnTransactions() throws Exception {
        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(firstUserId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(1000.00))
                .andExpect(jsonPath("$.meta.generatedAt").exists());

        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(secondUserId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(-500.00))
                .andExpect(jsonPath("$.meta.generatedAt").exists());

        mockMvc.perform(get("/api/projections/current")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(firstUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(1000.00))
                .andExpect(jsonPath("$.meta.generatedAt").exists());

        mockMvc.perform(get("/api/projections/current")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(secondUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(-500.00))
                .andExpect(jsonPath("$.meta.generatedAt").exists());
    }

    @Test
    void updatingOneUserTransactionsDoesNotAlterOtherUserProjection() throws Exception {
        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(firstUserId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(1000.00));

        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(secondUserId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(-500.00));

        persistTransaction(secondUserId, TransactionType.DESPESA, new BigDecimal("250.00"), LocalDate.now().plusDays(2));

        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(secondUserId))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(-750.00));

        mockMvc.perform(get("/api/projections/current")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(firstUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectedBalance").value(1000.00));
    }

    private UserEntity persistUser(String prefix) {
        UserEntity user = new UserEntity();
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@test.com");
        return userRepository.save(user);
    }

    private void persistTransaction(
            Long userId,
            TransactionType type,
            BigDecimal amount,
            LocalDate dueDate
    ) {
        UserEntity user = userRepository.findById(userId).orElseThrow();
        TransactionEntity transaction = new TransactionEntity();
        transaction.setUser(user);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setTransactionDate(LocalDate.now());
        transaction.setDueDate(dueDate);
        transaction.setStatus(TransactionStatus.A_VENCER);
        transactionRepository.save(transaction);
    }
}
