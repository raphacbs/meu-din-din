package com.meudindin.api.users;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.support.JwtTokenTestHelper;
import com.meudindin.api.users.web.UserPreferencesRequest;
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
class UserPreferencesIntegrationTest {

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
        user.setEmail("prefs-" + UUID.randomUUID() + "@test.com");
        userId = userRepository.save(user).getId();

        UserEntity other = new UserEntity();
        other.setEmail("prefs-other-" + UUID.randomUUID() + "@test.com");
        otherUserId = userRepository.save(other).getId();
    }

    @Test
    void getReturnsDefaultBlockPastMonthMutationsTrue() throws Exception {
        mockMvc.perform(get("/api/users/me/preferences")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blockPastMonthMutations").value(true));
    }

    @Test
    void putUpdatesPreferenceAndPersists() throws Exception {
        mockMvc.perform(put("/api/users/me/preferences")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UserPreferencesRequest(false)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blockPastMonthMutations").value(false));

        mockMvc.perform(get("/api/users/me/preferences")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blockPastMonthMutations").value(false));
    }

    @Test
    void preferencesAreIsolatedPerUser() throws Exception {
        mockMvc.perform(put("/api/users/me/preferences")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UserPreferencesRequest(false)))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me/preferences")
                        .cookie(JwtTokenTestHelper.accessTokenCookie(otherUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blockPastMonthMutations").value(true));
    }
}
