package com.agrilink;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdditionalApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@agrilink.test";
    }

    private String registerAndGetToken(String email) throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", "AgriLink Test User",
                "email", email,
                "password", "agrilink-test-password",
                "phone", "0912345678",
                "accountType", "CUSTOMER",
                "providerType", "INDIVIDUAL",
                "region", "Amhara",
                "town", "Bahir Dar"
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return response.get("token").asText();
    }

    @Test
    void registrationRejectsPasswordShorterThanEightCharacters() throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", "Test User",
                "email", uniqueEmail(),
                "password", "123",
                "phone", "0912345678",
                "accountType", "CUSTOMER"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationRejectsDuplicateEmail() throws Exception {
        String email = uniqueEmail();
        registerAndGetToken(email);

        Map<String, Object> body = Map.of(
                "fullName", "Another User",
                "email", email,
                "password", "agrilink-test-password",
                "phone", "0912345678",
                "accountType", "CUSTOMER"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict());
    }

    @Test
    void profileCanBeReadAndUpdatedByAuthenticatedUser() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").exists());

        Map<String, Object> update = Map.of(
                "fullName", "Updated AgriLink User",
                "phone", "0911111111",
                "region", "Oromia",
                "town", "Adama"
        );

        mockMvc.perform(put("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated AgriLink User"))
                .andExpect(jsonPath("$.town").value("Adama"));
    }

    @Test
    void profileCannotBeReadWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidatesTheSession() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordRecoveryRejectsInvalidVerificationCode() throws Exception {
        Map<String, Object> body = Map.of(
                "email", uniqueEmail(),
                "code", "wrong"
        );

        mockMvc.perform(post("/api/auth/verify-reset-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordRecoveryRejectsShortNewPassword() throws Exception {
        Map<String, Object> body = Map.of(
                "email", uniqueEmail(),
                "code", "123456",
                "newPassword", "123"
        );

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productAndEquipmentCategoriesArePublic() throws Exception {
        mockMvc.perform(get("/api/product-categories"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/equipment-categories"))
                .andExpect(status().isOk());
    }

    @Test
    void marketplaceListingsCanBeViewedWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/equipment"))
                .andExpect(status().isOk());
    }

    @Test
    void publicMessagesAndNotificationsCanBeViewedWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/messages"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/messages/contacts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk());
    }

    @Test
    void authenticatedUserCanAccessMessagesAndNotifications() throws Exception {
        String token = registerAndGetToken(uniqueEmail());

        mockMvc.perform(get("/api/messages")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/messages/contacts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
