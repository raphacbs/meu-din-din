package com.meudindin.api.sdui;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.support.JwtTokenTestHelper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SduiContractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private Long generalUserId;
    private Long betaUserId;

    @BeforeEach
    void setUp() {
        generalUserId = persistUser("general", "general", "1.1.0").getId();
        betaUserId = persistUser("beta", "beta", "1.1.0").getId();
    }

    @Test
    void listingEndpointReturnsStandardSduiEnvelope() throws Exception {
        mockMvc.perform(get("/api/transactions/sdui/listing")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .header("X-App-Version", "1.1.0")
                        .header("X-Client-Cohort", "general"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.screenId").value("transactions-listing"))
                .andExpect(jsonPath("$.data.components").isArray())
                .andExpect(jsonPath("$.meta.schemaVersion").value("1"))
                .andExpect(jsonPath("$.meta.count").exists())
                .andExpect(jsonPath("$.links.self").value("/api/transactions/sdui/listing"))
                .andExpect(jsonPath("$.links.catalog").value("/api/sdui/catalog"))
                .andExpect(jsonPath("$.data.components[0].type").value("transaction-list"))
                .andExpect(jsonPath("$.data.components[0].version").value("1"))
                .andExpect(jsonPath("$.data.components[0].props").exists())
                .andExpect(jsonPath("$.data.components[0].fallback").doesNotExist());
    }

    @Test
    void extractEndpointReturnsStandardSduiEnvelope() throws Exception {
        mockMvc.perform(get("/api/transactions/sdui/extract")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .header("X-App-Version", "1.1.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.screenId").value("transactions-extract"))
                .andExpect(jsonPath("$.meta.schemaVersion").value("1"))
                .andExpect(jsonPath("$.links.self").value("/api/transactions/sdui/extract"))
                .andExpect(jsonPath("$.links.catalog").value("/api/sdui/catalog"))
                .andExpect(jsonPath("$.data.components[0].type").value("statement-summary"));
    }

    @Test
    void projectionEndpointReturnsStandardSduiEnvelope() throws Exception {
        mockMvc.perform(post("/api/projections/recalculate")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/projections/sdui")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .header("X-App-Version", "1.1.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.screenId").value("balance-projection"))
                .andExpect(jsonPath("$.meta.schemaVersion").value("1"))
                .andExpect(jsonPath("$.meta.generatedAt").exists())
                .andExpect(jsonPath("$.links.self").value("/api/projections/sdui"))
                .andExpect(jsonPath("$.data.components[0].type").value("projection-summary"));
    }

    @Test
    void betaCohortReceivesProgressiveComponent() throws Exception {
        mockMvc.perform(get("/api/transactions/sdui/listing")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(betaUserId))
                        .header("X-App-Version", "1.1.0")
                        .header("X-Client-Cohort", "beta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.components[1].type").value("insight-card"))
                .andExpect(jsonPath("$.data.components[1].version").value("1"));
    }

    @Test
    void generalCohortDoesNotReceiveProgressiveComponent() throws Exception {
        mockMvc.perform(get("/api/transactions/sdui/listing")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .header("X-App-Version", "1.1.0")
                        .header("X-Client-Cohort", "general"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.components.length()").value(1))
                .andExpect(jsonPath("$.data.components[0].type").value("transaction-list"));
    }

    @Test
    void catalogEndpointExposesCompatibilityMatrix() throws Exception {
        mockMvc.perform(get("/api/sdui/catalog")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(generalUserId))
                        .header("X-App-Version", "1.1.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.supportedComponents").isArray())
                .andExpect(jsonPath("$.data.compatibilityMatrix['1.1.0']").isArray())
                .andExpect(jsonPath("$.data.componentStructure.type").value("string"))
                .andExpect(jsonPath("$.meta.schemaVersion").value("1"))
                .andExpect(jsonPath("$.meta.appVersion").value("1.1.0"))
                .andExpect(jsonPath("$.links.self").value("/api/sdui/catalog"));
    }

    private UserEntity persistUser(String prefix, String cohort, String appVersion) {
        UserEntity user = new UserEntity();
        user.setEmail(prefix + "-" + UUID.randomUUID() + "@test.com");
        user.setCohort(cohort);
        user.setAppVersion(appVersion);
        return userRepository.save(user);
    }
}
