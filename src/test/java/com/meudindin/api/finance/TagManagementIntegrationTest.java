package com.meudindin.api.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.TagRenameRequest;
import com.meudindin.api.finance.web.TagUpsertRequest;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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

@SpringBootTest
@AutoConfigureMockMvc
class TagManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private Long userId;
    private Long otherUserId;

    @BeforeEach
    void setUp() {
        UserEntity user = new UserEntity();
        user.setEmail("tags-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();

        UserEntity other = new UserEntity();
        other.setEmail("tags-other-" + UUID.randomUUID() + "@test.com");
        otherUserId = userRepository.save(other).getId();
    }

    @Test
    void listReturnsDistinctTagsWithUsageCount() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado", "fixo"));
        createTransaction(userId, "Conta B", List.of("mercado"));

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].name").value("FIXO"))
                .andExpect(jsonPath("$.data[0].usageCount").value(1))
                .andExpect(jsonPath("$.data[0].color").value("#64748B"))
                .andExpect(jsonPath("$.data[1].name").value("MERCADO"))
                .andExpect(jsonPath("$.data[1].usageCount").value(2))
                .andExpect(jsonPath("$.data[1].color").value("#64748B"));
    }

    @Test
    void upsertCreatesAndUpdatesTagColor() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado"));

        mockMvc.perform(put("/api/tags")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagUpsertRequest("mercado", "#FF5733")))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("MERCADO"))
                .andExpect(jsonPath("$.data.color").value("#FF5733"))
                .andExpect(jsonPath("$.data.usageCount").value(1));

        mockMvc.perform(put("/api/tags")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagUpsertRequest("mercado", "#22C55E")))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.color").value("#22C55E"));

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].color").value("#22C55E"));
    }

    @Test
    void renameUpdatesCatalogColorEntry() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado"));

        mockMvc.perform(put("/api/tags")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagUpsertRequest("mercado", "#FF5733")))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/tags/rename")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagRenameRequest("mercado", "SUPERMERCADO")))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("SUPERMERCADO"))
                .andExpect(jsonPath("$.data[0].color").value("#FF5733"));
    }

    @Test
    void renameUpdatesAllOccurrences() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado"));
        createTransaction(userId, "Conta B", List.of("mercado"));

        mockMvc.perform(put("/api/tags/rename")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagRenameRequest("mercado", "SUPERMERCADO")))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.renamedCount").value(2))
                .andExpect(jsonPath("$.data.mergedCount").value(0));

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("SUPERMERCADO"))
                .andExpect(jsonPath("$.data[0].usageCount").value(2));
    }

    @Test
    void renameMergesWhenTargetAlreadyExistsOnSameTransaction() throws Exception {
        createTransaction(userId, "Conta A", List.of("foo", "bar"));

        mockMvc.perform(put("/api/tags/rename")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagRenameRequest("foo", "bar")))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.renamedCount").value(0))
                .andExpect(jsonPath("$.data.mergedCount").value(1));

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("BAR"))
                .andExpect(jsonPath("$.data[0].usageCount").value(1));
    }

    @Test
    void deleteRemovesTagFromAllTransactions() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado", "fixo"));
        createTransaction(userId, "Conta B", List.of("mercado"));

        mockMvc.perform(delete("/api/tags/" + encode("mercado"))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("FIXO"));
    }

    @Test
    void tagOperationsAreIsolatedPerUser() throws Exception {
        createTransaction(userId, "Conta A", List.of("mercado"));
        createTransaction(otherUserId, "Conta B", List.of("mercado"));

        mockMvc.perform(delete("/api/tags/" + encode("mercado"))
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/tags").cookie(JwtTokenTestHelper.accessTokenCookie(otherUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("MERCADO"));
    }

    private void createTransaction(Long ownerId, String description, List<String> tags) throws Exception {
        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.DESPESA,
                new BigDecimal("50.00"),
                description,
                LocalDate.now(),
                LocalDate.now().plusDays(5),
                null,
                tags,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/transactions")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated());
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
