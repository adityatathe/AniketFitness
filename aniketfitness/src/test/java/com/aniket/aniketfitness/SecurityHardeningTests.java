package com.aniket.aniketfitness;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityHardeningTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedApiRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/trainer/dashboard"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/client/dashboard"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedPageRequestsRedirectToLogin() throws Exception {
        mockMvc.perform(get("/trainer/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=auth"));

        mockMvc.perform(get("/client/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=auth"));
    }

    @Test
    void clientRoleIsForbiddenFromTrainerRoutesAndApis() throws Exception {
        MockHttpSession clientSession = new MockHttpSession();
        clientSession.setAttribute("AUTH_USER_ID", java.util.UUID.randomUUID().toString());
        clientSession.setAttribute("AUTH_ROLE", "CLIENT");

        mockMvc.perform(get("/api/trainer/dashboard").session(clientSession))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/trainer/dashboard").session(clientSession))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?error=forbidden"));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        MockHttpSession clientSession = new MockHttpSession();
        clientSession.setAttribute("AUTH_USER_ID", java.util.UUID.randomUUID().toString());
        clientSession.setAttribute("AUTH_ROLE", "CLIENT");

        mockMvc.perform(post("/api/client/progress/weight")
                .session(clientSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"weightKg\": 70}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void securityHeadersArePresent() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
            .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
    }
}
