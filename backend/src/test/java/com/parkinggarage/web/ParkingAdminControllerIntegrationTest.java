package com.parkinggarage.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkinggarage.PostgresTestBase;
import com.parkinggarage.repository.ParkingSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
@WithMockUser
class ParkingAdminControllerIntegrationTest extends PostgresTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ParkingSessionRepository parkingSessionRepository;

    @BeforeEach
    void clearSessions() {
        parkingSessionRepository.deleteAll();
    }

    @Test
    void adminListsParkingsInProgressWithARunningTotal() throws Exception {
        enter("ABC-123", 3);
        enter("XYZ-789", 1);

        mockMvc.perform(get("/api/admin/parkings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                // ordered by spot, not by arrival
                .andExpect(jsonPath("$[0].spotNumber", is(1)))
                .andExpect(jsonPath("$[0].licensePlate", is("XYZ-789")))
                .andExpect(jsonPath("$[0].runningPriceEuros", is(0.50)))
                .andExpect(jsonPath("$[0].entryTime").isNotEmpty())
                .andExpect(jsonPath("$[1].spotNumber", is(3)))
                .andExpect(jsonPath("$[1].licensePlate", is("ABC-123")));
    }

    @Test
    void adminForceExitEndsTheParkingAndFreesTheSpot() throws Exception {
        long id = enter("ABC-123", 2);

        mockMvc.perform(post("/api/admin/parkings/" + id + "/exit").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate", is("ABC-123")))
                .andExpect(jsonPath("$.priceEuros", is(0.50)));

        mockMvc.perform(get("/api/admin/parkings")).andExpect(jsonPath("$", hasSize(0)));
        // the spot is reusable, so the force exit released the unique constraints
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "NEW-1", "spotNumber", 2))))
                .andExpect(status().isCreated());
    }

    @Test
    void adminForceExitIsRejectedTwiceForTheSameParking() throws Exception {
        long id = enter("ABC-123", 2);
        mockMvc.perform(post("/api/admin/parkings/" + id + "/exit").with(csrf())).andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/parkings/" + id + "/exit").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("SESSION_NOT_FOUND")));
    }

    @Test
    void adminCorrectsALicencePlateTypedWrongAtTheGate() throws Exception {
        long id = enter("ABC-12", 2);

        mockMvc.perform(patch("/api/admin/parkings/" + id)
                        .with(csrf())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", " abc-123 "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate", is("ABC-123")));

        // the corrected plate is the one the exit gate now answers to
        mockMvc.perform(post("/api/parking/exit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "ABC-123"))))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotCorrectAPlateOntoACarAlreadyInTheGarage() throws Exception {
        enter("ABC-123", 1);
        long id = enter("XYZ-789", 2);

        mockMvc.perform(patch("/api/admin/parkings/" + id)
                        .with(csrf())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "ABC-123"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("ALREADY_PARKED")));
    }

    @Test
    void adminCancelsAParkingThatShouldNotHaveBeenRecorded() throws Exception {
        long id = enter("ABC-123", 4);

        mockMvc.perform(delete("/api/admin/parkings/" + id).with(csrf())).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/parkings")).andExpect(jsonPath("$", hasSize(0)));
        assertThat(parkingSessionRepository.findAll()).isEmpty();
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "NEW-1", "spotNumber", 4))))
                .andExpect(status().isCreated());
    }

    /** Drives a car in through the public gate and returns the id of the parking it started. */
    private long enter(String licensePlate, int spotNumber) throws Exception {
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", licensePlate, "spotNumber", spotNumber))))
                .andExpect(status().isCreated());
        return parkingSessionRepository.findActiveSessions().stream()
                .filter(session -> session.getSpotNumber() == spotNumber)
                .findFirst()
                .orElseThrow()
                .getId();
    }

    @Test
    @WithMockUser(username = "")
    void unauthenticatedCallersAreRejectedWithTheErrorContract() throws Exception {
        mockMvc.perform(get("/api/admin/parkings").with(anonymous()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("UNAUTHENTICATED")))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/admin/parkings/1/exit").with(anonymous()).with(csrf()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/admin/parkings/1").with(anonymous()).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mutatingCallsWithoutACsrfTokenAreRejected() throws Exception {
        long id = enter("ABC-123", 1);

        mockMvc.perform(post("/api/admin/parkings/" + id + "/exit"))
                .andExpect(status().isForbidden());

        // and the parking is untouched
        mockMvc.perform(get("/api/admin/parkings")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void theGatesStayPublic() throws Exception {
        mockMvc.perform(get("/api/parking/status").with(anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/api/parking/spots").with(anonymous())).andExpect(status().isOk());
        mockMvc.perform(post("/api/parking/entry")
                        .with(anonymous())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "PUB-1", "spotNumber", 5))))
                .andExpect(status().isCreated());
    }
}
