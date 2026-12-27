package com.parkinggarage.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkinggarage.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the real account created at startup, rather than a mocked principal, so the
 * password hashing and the user lookup are covered too.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class AuthControllerIntegrationTest extends PostgresTestBase {

    private static final String USERNAME = "vahtimestari";
    private static final String PASSWORD = "testisalasana";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loggingInOpensASessionThatReachesTheAdminApi() throws Exception {
        MockHttpSession session = logIn(USERNAME, PASSWORD);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is(USERNAME)));

        mockMvc.perform(get("/api/admin/parkings").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void theWrongPasswordIsRejectedWithTheErrorContract() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", USERNAME, "password", "vaara"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("BAD_CREDENTIALS")))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void anUnknownUserIsRejectedTheSameWayAsAWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", "eioleolemassa", "password", PASSWORD))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("BAD_CREDENTIALS")));
    }

    @Test
    void loggingOutEndsTheSession() throws Exception {
        MockHttpSession session = logIn(USERNAME, PASSWORD);

        mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/parkings").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anAnonymousCallerHasNoCurrentUser() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", is("UNAUTHENTICATED")));
    }

    private MockHttpSession logIn(String username, String password) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is(username)))
                .andReturn()
                .getRequest()
                .getSession(false);
    }
}
