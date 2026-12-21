package com.aniket.aniketfitness;

import com.aniket.aniketfitness.Service.MonthlyWindowService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monthly-window.enforce=true")
@AutoConfigureMockMvc
class MonthlyWindowTests {

    @Autowired
    private MonthlyWindowService windowService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void windowIsOpenOnlyFromFirstToFifth() {
        for (int day = 1; day <= 5; day++) {
            assertTrue(windowService.isWindowOpen(LocalDate.of(2026, 12, day)));
        }
        assertFalse(windowService.isWindowOpen(LocalDate.of(2026, 12, 6)));
        assertFalse(windowService.isWindowOpen(LocalDate.of(2026, 12, 21)));
        assertFalse(windowService.isWindowOpen(LocalDate.of(2026, 12, 30)));
        assertFalse(windowService.isWindowOpen(LocalDate.of(2026, 12, 31)));
    }

    @Test
    void weightAndMeasurementsRespectWindowWhileReportsAreAlwaysAllowed() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("AUTH_USER_ID", java.util.UUID.randomUUID().toString());
        session.setAttribute("AUTH_ROLE", "CLIENT");

        boolean openToday = windowService.isWindowOpen(LocalDate.now());
        if (!openToday) {
            mockMvc.perform(post("/api/client/progress/weight")
                    .session(session)
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"weightKg\": 70}"))
                .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/client/measurements")
                    .session(session)
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"chestCm\": 98}"))
                .andExpect(status().isForbidden());

            MockMultipartFile photo = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 }
            );
            mockMvc.perform(multipart("/api/client/photos")
                    .file(photo)
                    .session(session)
                    .with(csrf()))
                .andExpect(status().isForbidden());
        }

        // Health report upload is NOT blocked by monthly window (returns 400 on invalid dummy pdf, not 403)
        MockMultipartFile badReport = new MockMultipartFile(
            "file", "report.pdf", "application/pdf", new byte[] { 0x00, 0x01, 0x02, 0x03 }
        );
        mockMvc.perform(multipart("/api/client/reports")
                .file(badReport)
                .session(session)
                .with(csrf()))
            .andExpect(status().isBadRequest());
    }
}
