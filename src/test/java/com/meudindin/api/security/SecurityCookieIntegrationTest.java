package com.meudindin.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.domain.TransactionType;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.TransactionUpsertRequest;
import com.meudindin.api.security.web.LoginRequest;
import com.meudindin.api.support.TestUserHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityCookieIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private String userEmail;

    @BeforeEach
    void setUp() {
        userEmail = "security-" + UUID.randomUUID() + "@test.com";
        userRepository.save(TestUserHelper.userWithDefaultPassword(userEmail));
    }

    @Test
    void loginSetsHttpOnlyAccessTokenCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/session")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(userEmail))
                .andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains(JwtCookieNames.ACCESS_TOKEN);
        assertThat(setCookie).contains("HttpOnly");
    }

    @Test
    void protectedEndpointRequiresSessionCookie() throws Exception {
        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedCookieGrantsAccessToProtectedEndpoint() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/session")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(get("/api/transactions").cookie(login.getResponse().getCookies()))
                .andExpect(status().isOk());
    }

    @Test
    void mutatingRequestsRequireCsrfToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/session")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();

        TransactionUpsertRequest request = new TransactionUpsertRequest(
                TransactionType.RECEITA,
                new BigDecimal("10.00"),
                "Receita teste",
                LocalDate.now(),
                null,
                null,
                null,
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/transactions")
                        .cookie(login.getResponse().getCookies())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/transactions")
                        .cookie(login.getResponse().getCookies())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated());
    }

    @Test
    void logoutClearsSessionCookie() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/session")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(delete("/api/auth/session")
                        .cookie(login.getResponse().getCookies())
                        .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
    }

    @Test
    void corsPreflightAllowsConfiguredMobileOrigin() throws Exception {
        mockMvc.perform(options("/api/transactions")
                        .header(HttpHeaders.ORIGIN, "http://localhost:19006")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:19006"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }
}
