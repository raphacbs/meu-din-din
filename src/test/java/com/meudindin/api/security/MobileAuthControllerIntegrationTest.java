package com.meudindin.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.security.web.LoginRequest;
import com.meudindin.api.security.web.RegisterRequest;
import com.meudindin.api.support.TestUserHelper;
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
class MobileAuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private String userEmail;
    private String clientId;

    @BeforeEach
    void setUp() {
        userEmail = "mobile-" + UUID.randomUUID() + "@test.com";
        userRepository.save(TestUserHelper.userWithDefaultPassword(userEmail));
        clientId = UUID.randomUUID().toString();
    }

    @Test
    void mobileLoginWithValidCredentialsReturnsTokenWithoutCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/mobile/session")
                        .header("X-Client-Id", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(userEmail))
                .andExpect(jsonPath("$.data.id").exists())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .noneMatch(header -> header.contains(JwtCookieNames.ACCESS_TOKEN));
    }

    @Test
    void mobileLoginWithoutClientIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/mobile/session")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mobileLoginWithInvalidClientIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/mobile/session")
                        .header("X-Client-Id", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mobileLoginWithWrongPasswordReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/mobile/session")
                        .header("X-Client-Id", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, "wrong-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void mobileRegisterWithValidDataReturnsTokenWithoutCookie() throws Exception {
        String email = "mobile-register-" + UUID.randomUUID() + "@test.com";

        MvcResult result = mockMvc.perform(post("/api/auth/mobile/register")
                        .header("X-Client-Id", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(email, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.id").exists())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE))
                .noneMatch(header -> header.contains(JwtCookieNames.ACCESS_TOKEN));
        assertThat(userRepository.findByEmail(email)).isPresent();
    }

    @Test
    void mobileRegisterWithDuplicateEmailReturnsConflict() throws Exception {
        mockMvc.perform(post("/api/auth/mobile/register")
                        .header("X-Client-Id", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    @Test
    void protectedEndpointAuthenticatedViaBearerTokenReturnsOk() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/mobile/session")
                        .header("X-Client-Id", clientId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(userEmail, TestUserHelper.DEFAULT_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(login.getResponse().getContentAsString())
                .path("data")
                .path("token")
                .asText();

        mockMvc.perform(get("/api/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpointWithInvalidBearerTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/transactions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }
}
