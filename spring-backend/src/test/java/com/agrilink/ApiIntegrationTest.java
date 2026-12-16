package com.agrilink;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private RecordStore store;

    @Test
    void registrationLoginAndListingsDoNotStoreOrReturnNationalIds() throws Exception {
        String loginEmail = email("FARMER");
        String farmer = register("FARMER", loginEmail);
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", loginEmail, "password", "agrilink-test-password"))))
                .andExpect(status().isOk()).andReturn();
        assertNotNull(json.readTree(login.getResponse().getContentAsString()).get("token"));

        long productId = createProduct(farmer, "Privacy test crop", 12);
        String payload = jdbc.queryForObject("SELECT payload FROM products WHERE id=?", String.class, productId);
        assertNotNull(payload);
        assertFalse(payload.contains("PRIVATE-NATIONAL-ID"));
        assertFalse(payload.toLowerCase().contains("nationalid"));

        String publicListings = mvc.perform(get("/api/products")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String ownerListings = mvc.perform(get("/api/my/products").header("Authorization", bearer(farmer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(publicListings.contains("PRIVATE-NATIONAL-ID"));
        assertFalse(publicListings.toLowerCase().contains("nationalid"));
        assertFalse(ownerListings.toLowerCase().contains("nationalid"));

        String currentUser = mvc.perform(get("/api/auth/me").header("Authorization", bearer(farmer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long farmerId = json.readTree(currentUser).get("id").asLong();
        jdbc.update("INSERT INTO products(owner_id,category_id,payload) VALUES(?,?,?)", farmerId, 1,
                "{\"farmerId\":" + farmerId + ",\"sellerNationalId\":\"LEGACY-PRIVATE-ID\",\"sellerNationalIdLast4\":\"1234\",\"name\":\"Legacy listing\"}");
        jdbc.update("INSERT INTO orders(owner_id,related_id,payload) VALUES(?,?,?)", farmerId, farmerId,
                "{\"buyerIdentityProvided\":true,\"productName\":\"Legacy order\"}");
        store.run(new DefaultApplicationArguments());
        String legacyProduct = jdbc.queryForObject("SELECT payload FROM products ORDER BY id DESC LIMIT 1", String.class);
        String legacyOrder = jdbc.queryForObject("SELECT payload FROM orders ORDER BY id DESC LIMIT 1", String.class);
        assertFalse(legacyProduct.toLowerCase().contains("nationalid"));
        assertFalse(legacyProduct.contains("LEGACY-PRIVATE-ID"));
        assertFalse(legacyOrder.contains("buyerIdentityProvided"));
    }

    @Test
    void twoCustomersCannotBuyMoreThanRemainingStock() throws Exception {
        String farmer = register("FARMER");
        String firstBuyer = register("CUSTOMER");
        String secondBuyer = register("CUSTOMER");
        long productId = createProduct(farmer, "Concurrent crop", 5);
        addToCart(firstBuyer, productId, 4);
        addToCart(secondBuyer, productId, 4);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<MvcResult> first = executor.submit(() -> checkoutTogether(firstBuyer, ready, start));
            Future<MvcResult> second = executor.submit(() -> checkoutTogether(secondBuyer, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int firstStatus = first.get(15, TimeUnit.SECONDS).getResponse().getStatus();
            int secondStatus = second.get(15, TimeUnit.SECONDS).getResponse().getStatus();
            assertTrue((firstStatus == 200 && secondStatus == 409) || (firstStatus == 409 && secondStatus == 200));
        } finally {
            executor.shutdownNow();
        }

        JsonNode product = findProduct(productId);
        assertEquals(1.0, product.get("quantity").asDouble());
        String sales = mvc.perform(get("/api/orders/sales").header("Authorization", bearer(farmer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals(1, json.readTree(sales).size());
    }

    @Test
    void cartQuantityChangesRespectAvailableStock() throws Exception {
        String farmer = register("FARMER");
        String buyer = register("CUSTOMER");
        long productId = createProduct(farmer, "Cart quantity crop", 10);
        addToCart(buyer, productId, 1);
        JsonNode cart = json.readTree(mvc.perform(get("/api/cart").header("Authorization", bearer(buyer)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long cartItemId = cart.get("items").get(0).get("id").asLong();

        mvc.perform(patch("/api/cart/items/" + cartItemId).header("Authorization", bearer(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("quantity", 7))))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/cart/items/" + cartItemId).header("Authorization", bearer(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("quantity", 11))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rentalRequestsAreSerializedAndOnlyTheFarmerCanApproveOrReject() throws Exception {
        String farmer = register("FARMER");
        String firstRenter = register("CUSTOMER");
        String secondRenter = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Concurrent tractor");
        String startAt = "2030-05-01T08:00";
        String endAt = "2030-05-03T17:00";

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        MvcResult first;
        MvcResult second;
        try {
            Future<MvcResult> firstFuture = executor.submit(() -> requestRentalTogether(firstRenter, equipmentId, startAt, endAt, ready, start));
            Future<MvcResult> secondFuture = executor.submit(() -> requestRentalTogether(secondRenter, equipmentId, startAt, endAt, ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first = firstFuture.get(15, TimeUnit.SECONDS);
            second = secondFuture.get(15, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
        assertTrue((first.getResponse().getStatus() == 200 && second.getResponse().getStatus() == 409)
                || (first.getResponse().getStatus() == 409 && second.getResponse().getStatus() == 200));
        MvcResult acceptedRequest = first.getResponse().getStatus() == 200 ? first : second;
        long rentalId = json.readTree(acceptedRequest.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(patch("/api/rentals/" + rentalId + "/status").header("Authorization", bearer(firstRenter))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/rentals/" + rentalId + "/status").header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        MvcResult pendingRequest = requestRental(secondRenter, equipmentId, "2030-06-01T08:00", "2030-06-02T17:00");
        assertEquals(200, pendingRequest.getResponse().getStatus());
        long pendingId = json.readTree(pendingRequest.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(patch("/api/rentals/" + pendingId + "/status").header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk());
    }

    private MvcResult checkoutTogether(String token, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Checkout start timed out.");
        return mvc.perform(post("/api/cart/checkout").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("deliveryAddress", "Bahir Dar", "notes", ""))))
                .andReturn();
    }

    private MvcResult requestRentalTogether(String token, long equipmentId, String startAt, String endAt,
                                           CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Rental start timed out.");
        return requestRental(token, equipmentId, startAt, endAt);
    }

    private MvcResult requestRental(String token, long equipmentId, String startAt, String endAt) throws Exception {
        return mvc.perform(post("/api/rentals").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("equipmentId", equipmentId, "startAt", startAt,
                                "endAt", endAt, "notes", ""))))
                .andReturn();
    }

    private void addToCart(String token, long productId, double quantity) throws Exception {
        mvc.perform(post("/api/cart/items").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("productId", productId, "quantity", quantity))))
                .andExpect(status().isOk());
    }

    private long createProduct(String token, String name, double quantity) throws Exception {
        Map<String,Object> body = Map.of("name", name, "description", "Test listing", "categoryId", 1,
                "price", 10, "quantity", quantity, "unit", "KG", "location", "Bahir Dar",
                "imageUrls", List.of(), "nationalId", "PRIVATE-NATIONAL-ID-DO-NOT-STORE");
        MvcResult result = mvc.perform(post("/api/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createEquipment(String token, String name) throws Exception {
        Map<String,Object> body = Map.of("name", name, "description", "Test equipment", "categoryId", 1,
                "rentalPrice", 100, "priceUnit", "DAILY", "condition", "GOOD", "location", "Bahir Dar",
                "imageUrls", List.of(), "nationalId", "PRIVATE-NATIONAL-ID-DO-NOT-STORE");
        MvcResult result = mvc.perform(post("/api/equipment").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private JsonNode findProduct(long id) throws Exception {
        JsonNode rows = json.readTree(mvc.perform(get("/api/products")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        for (JsonNode row : rows) if (row.get("id").asLong() == id) return row;
        throw new AssertionError("Product not returned by the marketplace API.");
    }

    private String register(String accountType) throws Exception {
        return register(accountType, email(accountType));
    }

    private String register(String accountType, String email) throws Exception {
        Map<String,Object> body = Map.of("fullName", "Test " + accountType, "email", email,
                "password", "agrilink-test-password", "phone", "0912345678", "accountType", accountType,
                "providerType", "INDIVIDUAL", "region", "Amhara", "town", "Bahir Dar");
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk()).andReturn();
        JsonNode response = json.readTree(result.getResponse().getContentAsString());
        assertFalse(response.get("user").has("passwordHash"));
        return response.get("token").asText();
    }

    private String email(String role) { return role.toLowerCase() + "-" + UUID.randomUUID() + "@example.test"; }
    private String bearer(String token) { return "Bearer " + token; }
}
