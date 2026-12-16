package com.agrilink;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class RentalWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void customerCanRequestEquipment() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Customer rental tractor");

        MvcResult result = requestRental(
                customer, equipmentId, "2030-07-01T08:00", "2030-07-02T17:00");

        JsonNode rental = json.readTree(result.getResponse().getContentAsString());

        org.junit.jupiter.api.Assertions.assertEquals("PENDING", rental.get("status").asText());
        org.junit.jupiter.api.Assertions.assertTrue(rental.get("estimatedCost").asDouble() > 0);
    }

    @Test
    void farmerCannotRentTheirOwnEquipment() throws Exception {
        String farmer = register("FARMER");
        long equipmentId = createEquipment(farmer, "Farmer own tractor");

        org.junit.jupiter.api.Assertions.assertEquals(400, requestRental(farmer, equipmentId, "2030-07-03T08:00", "2030-07-04T17:00").getResponse().getStatus());
    }

    @Test
    void rentalBeforeEquipmentAvailabilityIsRejected() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");

        long equipmentId = createEquipment(
                farmer, "Limited availability tractor", "2030-08-10", "2030-08-30");

        org.junit.jupiter.api.Assertions.assertEquals(400, requestRental(customer, equipmentId, "2030-08-01T08:00", "2030-08-05T17:00").getResponse().getStatus());
    }

    @Test
    void rentalAfterEquipmentAvailabilityIsRejected() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");

        long equipmentId = createEquipment(
                farmer, "Date limited equipment", "2030-08-10", "2030-08-30");

        org.junit.jupiter.api.Assertions.assertEquals(400, requestRental(customer, equipmentId, "2030-08-25T08:00", "2030-09-02T17:00").getResponse().getStatus());
    }

    @Test
    void overlappingRentalRequestIsRejected() throws Exception {
        String farmer = register("FARMER");
        String firstCustomer = register("CUSTOMER");
        String secondCustomer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Overlap test tractor");

        org.junit.jupiter.api.Assertions.assertEquals(200, requestRental(firstCustomer, equipmentId, "2030-09-01T08:00", "2030-09-05T17:00").getResponse().getStatus());

        org.junit.jupiter.api.Assertions.assertEquals(409, requestRental(secondCustomer, equipmentId, "2030-09-03T08:00", "2030-09-06T17:00").getResponse().getStatus());
    }

    @Test
    void equipmentOwnerCanApproveRentalRequest() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Approval test tractor");

        long rentalId = createRentalAndGetId(
                customer, equipmentId, "2030-10-01T08:00", "2030-10-02T17:00");

        mockMvc.perform(patch("/api/rentals/" + rentalId + "/status")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void equipmentOwnerCanRejectRentalRequest() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Rejection test tractor");

        long rentalId = createRentalAndGetId(
                customer, equipmentId, "2030-11-01T08:00", "2030-11-02T17:00");

        mockMvc.perform(patch("/api/rentals/" + rentalId + "/status")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void renterCanCancelTheirOwnRequest() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Cancellation test tractor");

        long rentalId = createRentalAndGetId(
                customer, equipmentId, "2030-12-01T08:00", "2030-12-02T17:00");

        mockMvc.perform(patch("/api/rentals/" + rentalId + "/status")
                        .header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void unrelatedUserCannotUpdateRentalRequest() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        String otherCustomer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Rental ownership tractor");

        long rentalId = createRentalAndGetId(
                customer, equipmentId, "2031-01-01T08:00", "2031-01-02T17:00");

        mockMvc.perform(patch("/api/rentals/" + rentalId + "/status")
                        .header("Authorization", bearer(otherCustomer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerCannotSetAnInvalidRentalStatus() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Invalid status tractor");

        long rentalId = createRentalAndGetId(
                customer, equipmentId, "2031-02-01T08:00", "2031-02-02T17:00");

        mockMvc.perform(patch("/api/rentals/" + rentalId + "/status")
                        .header("Authorization", bearer(farmer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INVALID_STATUS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void renterAndOwnerCanViewTheirRentalRequests() throws Exception {
        String farmer = register("FARMER");
        String customer = register("CUSTOMER");
        long equipmentId = createEquipment(farmer, "Rental list tractor");

        createRentalAndGetId(
                customer, equipmentId, "2031-03-01T08:00", "2031-03-02T17:00");

        JsonNode renterRequests = json.readTree(
                mockMvc.perform(get("/api/rentals/mine")
                                .header("Authorization", bearer(customer)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        JsonNode ownerRequests = json.readTree(
                mockMvc.perform(get("/api/rentals/received")
                                .header("Authorization", bearer(farmer)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());

        org.junit.jupiter.api.Assertions.assertTrue(renterRequests.size() >= 1);
        org.junit.jupiter.api.Assertions.assertTrue(ownerRequests.size() >= 1);
    }

    @Test
    void unauthenticatedUserCannotCreateRentalRequest() throws Exception {
        mockMvc.perform(post("/api/rentals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "equipmentId", 1,
                                "startAt", "2031-04-01T08:00",
                                "endAt", "2031-04-02T17:00",
                                "notes", ""
                        ))))
                .andExpect(status().isUnauthorized());
    }

    private long createEquipment(String token, String name) throws Exception {
        return createEquipment(token, name, null, null);
    }

    private long createEquipment(
            String token, String name, String availableFrom, String availableTo)
            throws Exception {

        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("name", name);
        body.put("description", "Rental workflow test equipment");
        body.put("categoryId", 1);
        body.put("rentalPrice", 100);
        body.put("priceUnit", "DAILY");
        body.put("condition", "GOOD");
        body.put("location", "Bahir Dar");
        body.put("imageUrls", List.of());

        if (availableFrom != null) {
            body.put("availableFrom", availableFrom);
        }
        if (availableTo != null) {
            body.put("availableTo", availableTo);
        }

        MvcResult result = mockMvc.perform(post("/api/equipment")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();

        return json.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private MvcResult requestRental(
            String token, long equipmentId, String startAt, String endAt)
            throws Exception {

        return mockMvc.perform(post("/api/rentals")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "equipmentId", equipmentId,
                                "startAt", startAt,
                                "endAt", endAt,
                                "notes", "Rental workflow test"
                        ))))
                .andReturn();
    }

    private long createRentalAndGetId(
            String token, long equipmentId, String startAt, String endAt)
            throws Exception {

        MvcResult result = requestRental(token, equipmentId, startAt, endAt);

        org.junit.jupiter.api.Assertions.assertEquals(
                200, result.getResponse().getStatus(),
                result.getResponse().getContentAsString());

        return json.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String register(String accountType) throws Exception {
        String email = accountType.toLowerCase() + "-"
                + UUID.randomUUID() + "@example.test";

        Map<String, Object> body = Map.of(
                "fullName", "Rental Test " + accountType,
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