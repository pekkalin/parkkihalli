package com.parkinggarage.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkinggarage.repository.ParkingSessionRepository;
import com.parkinggarage.PostgresTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class ParkingControllerIntegrationTest extends PostgresTestBase {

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
    void fullEntryExitCycleAndErrorPaths() throws Exception {
        mockMvc.perform(get("/api/parking/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity", is(5)));

        // fill all 5 spots
        for (int spot = 1; spot <= 5; spot++) {
            mockMvc.perform(post("/api/parking/entry")
                            .contentType("application/json")
                            .content(objectMapper.writeValueAsString(
                                    Map.of("licensePlate", "PLATE-" + spot, "spotNumber", spot))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.spotNumber", is(spot)));
        }

        mockMvc.perform(get("/api/parking/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFull", is(true)));

        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "PLATE-6", "spotNumber", 5))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("SPOT_OCCUPIED")));

        mockMvc.perform(post("/api/parking/exit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "PLATE-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate", is("PLATE-1")))
                .andExpect(jsonPath("$.priceEuros", is(0.50)));

        // spots 2-5 are still occupied after PLATE-1 left, so spot 2 still conflicts
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "PLATE-7", "spotNumber", 2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("SPOT_OCCUPIED")));

        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "PLATE-NEW", "spotNumber", 1))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/parking/exit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "UNKNOWN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("SESSION_NOT_FOUND")));
    }

    @Test
    void licensePlateIsNormalizedSoTheSameCarCannotParkTwice() throws Exception {
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "abc-123", "spotNumber", 1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate", is("ABC-123")));

        // same car, different spelling, different spot -> rejected
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", " ABC-123 ", "spotNumber", 2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("ALREADY_PARKED")));

        // exit works with a different spelling too
        mockMvc.perform(post("/api/parking/exit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "Abc-123 "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate", is("ABC-123")));
    }

    /**
     * The one-active-parking-per-spot and per-plate constraints only apply while the active
     * columns hold a value, so completed sessions must be able to pile up with those columns
     * null. Nothing else exercises more than one completed session at a time.
     */
    @Test
    void completedSessionsAccumulateAndFreeTheSpotAndPlateForReuse() throws Exception {
        for (int round = 1; round <= 2; round++) {
            mockMvc.perform(post("/api/parking/entry")
                            .contentType("application/json")
                            .content(objectMapper.writeValueAsString(
                                    Map.of("licensePlate", "ABC-123", "spotNumber", 1))))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/api/parking/exit")
                            .contentType("application/json")
                            .content(objectMapper.writeValueAsString(Map.of("licensePlate", "ABC-123"))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "XYZ-789", "spotNumber", 1))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/parking/exit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("licensePlate", "XYZ-789"))))
                .andExpect(status().isOk());

        assertThat(parkingSessionRepository.findAll()).hasSize(3);
        assertThat(parkingSessionRepository.countActiveSessions()).isZero();
    }

    @Test
    void spotsEndpointReportsOccupancyInSpotOrder() throws Exception {
        mockMvc.perform(post("/api/parking/entry")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("licensePlate", "ABC-123", "spotNumber", 2))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/parking/spots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].spotNumber", is(1)))
                .andExpect(jsonPath("$[0].free", is(true)))
                .andExpect(jsonPath("$[1].spotNumber", is(2)))
                .andExpect(jsonPath("$[1].free", is(false)))
                .andExpect(jsonPath("$[4].spotNumber", is(5)))
                .andExpect(jsonPath("$[4].free", is(true)));
    }

    @Test
    void malformedJsonFollowsTheErrorContract() throws Exception {
        mockMvc.perform(post("/api/parking/exit").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("BAD_REQUEST")))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").doesNotExist());
    }

    @Test
    void clientSideRoutesAreServedTheSinglePageButApiPathsStillReturn404() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        mockMvc.perform(get("/api/parking/foo"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("NOT_FOUND")));
    }

    @Test
    void unsupportedMethodFollowsTheErrorContract() throws Exception {
        mockMvc.perform(delete("/api/parking/status"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error", is("METHOD_NOT_ALLOWED")))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
