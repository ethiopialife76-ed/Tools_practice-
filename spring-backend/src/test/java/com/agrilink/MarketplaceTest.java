package com.agrilink;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MarketplaceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void farmerCanCreateProductAndEquipmentListings() throws Exception {
        String farmer = registerAndGetToken("FARMER");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("Test maize", 10, 20))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/equipment")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(equipmentBody("Test tractor", 100))))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotCreateProductOrEquipmentListings() throws Exception {
        String customer = registerAndGetToken("CUSTOMER");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("Customer product", 10, 5))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/equipment")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(equipmentBody("Customer tractor", 100))))
                .andExpect(status().isForbidden());
    }

    @Test
    void productCreationRejectsInvalidPriceAndQuantity() throws Exception {
        String farmer = registerAndGetToken("FARMER");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("Invalid price", 0, 10))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("Invalid quantity", 10, 0))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void equipmentCreationRejectsInvalidRentalPrice() throws Exception {
        String farmer = registerAndGetToken("FARMER");

        mockMvc.perform(post("/api/equipment")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(equipmentBody("Invalid tractor", 0))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void farmerCanUpdateTheirOwnProduct() throws Exception {
        String farmer = registerAndGetToken("FARMER");
        long productId = createProduct(farmer, "Original maize");

        Map<String, Object> update = productBody("Updated maize", 15, 30);

        mockMvc.perform(put("/api/products/" + productId)
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(update)))
                .andExpect(status().isOk());
    }

    @Test
    void farmerCannotUpdateOrDeleteAnotherFarmersProduct() throws Exception {
        String firstFarmer = registerAndGetToken("FARMER");
        String secondFarmer = registerAndGetToken("FARMER");

        long productId = createProduct(firstFarmer, "First farmer maize");

        mockMvc.perform(put("/api/products/" + productId)
                        .header("Authorization", bearer(secondFarmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("Unauthorized update", 20, 20))))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/products/" + productId)
                        .header("Authorization", bearer(secondFarmer)))
                .andExpect(status().isNotFound());
    }

    @Test
    void farmerCanRemoveTheirOwnProduct() throws Exception {
        String farmer = registerAndGetToken("FARMER");
        long productId = createProduct(farmer, "Product to remove");

        mockMvc.perform(delete("/api/products/" + productId)
                        .header("Authorization", bearer(farmer)))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedUserCannotCreateMarketplaceListings() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody("No login product", 10, 5))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(equipmentBody("No login equipment", 100))))
                .andExpect(status().isUnauthorized());
    }

    private long createProduct(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(productBody(name, 10, 20))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = json.readTree(result.getResponse().getContentAsString());
        return response.get("id").asLong();
    }

    private Map<String, Object> productBody(String name, double price, double quantity) {
        return Map.of(
                "name", name,
                "description", "Marketplace test product",
                "categoryId", 1,
                "price", price,
                "quantity", quantity,
                "unit", "KG",
                "location", "Bahir Dar",
                "imageUrls", List.of()
        );
    }

    private Map<String, Object> equipmentBody(String name, double rentalPrice) {
        return Map.of(
                "name", name,
                "description", "Marketplace test equipment",
                "categoryId", 1,
                "rentalPrice", rentalPrice,
                "priceUnit", "DAILY",
                "condition", "GOOD",
                "location", "Bahir Dar",
                "imageUrls", List.of()
        );
    }

    private String registerAndGetToken(String accountType) throws Exception {
        String email = accountType.toLowerCase() + "-" + UUID.randomUUID() + "@example.test";

        Map<String, Object> body = Map.of(
                "fullName", "Marketplace Test " + accountType,
                "email", email,
                "password", "agrilink-test-password",
                "phone", "0912345678",
                "accountType", accountType,
                "providerType", "INDIVIDUAL",
                "region", "Amhara",
                "town", "Bahir Dar"
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        return json.readTree(result.getResponse().getContentAsString())
                .get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}