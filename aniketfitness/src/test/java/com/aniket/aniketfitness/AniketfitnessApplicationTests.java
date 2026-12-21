package com.aniket.aniketfitness;

import com.aniket.aniketfitness.model.User;
import com.aniket.aniketfitness.repository.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.monthly-window.enforce=false")
@AutoConfigureMockMvc
@Transactional
class AniketfitnessApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @Test
    void contextLoads() {
    }

    @Test
    void allPublicClientAndApiRoutesWorkCleanly() throws Exception {
        for (String path : List.of("/", "/login", "/register", "/signup", "/verify", "/welcome", "/complete-profile")) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/client/session"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(false));

        mockMvc.perform(get("/api/client/dashboard"))
            .andExpect(status().isUnauthorized());

        User user = new User();
        user.setEmail("smoke-test@aniketfitness.local");
        user.setFullName("Smoke Tester");
        user.setAge(25);
        user.setRole(User.Role.CLIENT);
        user.setIsActive(true);
        user = users.save(user);

        MockHttpSession clientSession = new MockHttpSession();
        clientSession.setAttribute("AUTH_USER_ID", user.getId().toString());
        clientSession.setAttribute("AUTH_ROLE", "CLIENT");

        for (String path : List.of(
            "/client/dashboard", "/client/profile", "/client/shared-videos",
            "/client/workout-session", "/client/my-progress", "/client/measurements",
            "/client/progress-photos", "/client/health-reports", "/client/attendance",
            "/client/workout-schedule"
        )) {
            mockMvc.perform(get(path).session(clientSession)).andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/client/session").session(clientSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true));

        mockMvc.perform(get("/api/client/dashboard").session(clientSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.fullName").value("Smoke Tester"))
            .andExpect(jsonPath("$.todayWorkout.title").exists())
            .andExpect(jsonPath("$.progress.goalPercent").exists());

        mockMvc.perform(post("/api/client/progress/weight")
                .session(clientSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"weightKg\": 74.5}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(post("/api/client/measurements")
                .session(clientSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"chestCm\": 98, \"waistCm\": 80}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/client/profile")
                .session(clientSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\": \"Smoke Updated\", \"age\": 26, \"heightCm\": 176, \"sex\": \"Male\", \"goals\": \"Strength\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/client/notifications/read")
                .session(clientSession)
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ok").value(true));

        mockMvc.perform(get("/api/client/dashboard").session(clientSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.fullName").value("Smoke Updated"))
            .andExpect(jsonPath("$.progress.currentWeightKg").value(74.5))
            .andExpect(jsonPath("$.progress.measurementCount").value(1));

        // Client cannot access trainer APIs
        mockMvc.perform(get("/api/trainer/dashboard").session(clientSession))
            .andExpect(status().isForbidden());

        User trainer = new User();
        trainer.setEmail("smoke-trainer@aniketfitness.local");
        trainer.setFullName("Smoke Trainer");
        trainer.setRole(User.Role.TRAINER);
        trainer.setIsActive(true);
        trainer = users.saveAndFlush(trainer);

        MockHttpSession trainerSession = new MockHttpSession();
        trainerSession.setAttribute("AUTH_USER_ID", trainer.getId().toString());
        trainerSession.setAttribute("AUTH_ROLE", "TRAINER");

        for (String path : List.of(
            "/trainer/dashboard", "/trainer/clients", "/trainer/exercise-library",
            "/trainer/workout-builder", "/trainer/workout-schedule", "/trainer/attendance",
            "/trainer/video-library"
        )) {
            mockMvc.perform(get(path).session(trainerSession)).andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/client/session").session(trainerSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true))
            .andExpect(jsonPath("$.role").value("TRAINER"));

        mockMvc.perform(get("/api/trainer/dashboard").session(trainerSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role").value("TRAINER"))
            .andExpect(jsonPath("$.clients").isArray());

        String exResp = mockMvc.perform(post("/api/trainer/exercises")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Smoke Bench Press\",\"muscleGroup\":\"Chest\",\"equipment\":\"Barbell\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String exId = exResp.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        String planResp = mockMvc.perform(post("/api/trainer/plans")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Smoke Push Plan\",\"notes\":\"Warm up first\",\"exercises\":[{\"exerciseId\":\"" + exId + "\",\"targetSets\":3,\"targetReps\":\"8-12\",\"restSeconds\":90}]}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String planId = planResp.replaceAll(".*\"planId\":\"([^\"]+)\".*", "$1");

        String schedResp = mockMvc.perform(post("/api/trainer/schedule")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"" + user.getId() + "\",\"planId\":\"" + planId + "\",\"date\":\"" + java.time.LocalDate.now() + "\",\"time\":\"07:30\",\"durationMin\":45}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String scheduleId = schedResp.replaceAll(".*\"scheduleId\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/trainer/schedule/" + scheduleId + "/attendance")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"PRESENT\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/trainer/clients/" + user.getId() + "/membership")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"ACTIVATE\",\"days\":30,\"planName\":\"Monthly Pro\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/trainer/clients/" + user.getId()).session(trainerSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.membership.active").value(true))
            .andExpect(jsonPath("$.analytics.totalSessions").exists())
            .andExpect(jsonPath("$.measurements").isArray())
            .andExpect(jsonPath("$.photos").isArray())
            .andExpect(jsonPath("$.reports").isArray());

        // Test Google OAuth onboarding flow & medical conditions visibility on Trainer dashboard
        User oauthUser = new User();
        oauthUser.setEmail("oauth-onboard@aniketfitness.local");
        oauthUser.setFullName("OAuth Member");
        oauthUser.setRole(User.Role.CLIENT);
        oauthUser.setIsActive(true);
        oauthUser = users.saveAndFlush(oauthUser);

        MockHttpSession onboardSession = new MockHttpSession();
        onboardSession.setAttribute("AUTH_USER_ID", oauthUser.getId().toString());
        onboardSession.setAttribute("AUTH_ROLE", "CLIENT");
        onboardSession.setAttribute("ONBOARDING_REQUIRED", true);

        mockMvc.perform(get("/api/client/session").session(onboardSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authenticated").value(true))
            .andExpect(jsonPath("$.needsOnboarding").value(true));

        mockMvc.perform(post("/api/client/onboarding")
                .session(onboardSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"age\":24,\"phone\":\"9876543210\",\"gender\":\"Male\",\"medicalConditions\":\"Mild knee pain\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.redirect").value("/client/dashboard"));

        mockMvc.perform(get("/api/client/session").session(onboardSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.needsOnboarding").value(false));

        mockMvc.perform(get("/api/trainer/clients/" + oauthUser.getId()).session(trainerSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profile.medicalNotes").value("Mild knee pain"))
            .andExpect(jsonPath("$.profile.phone").value("+919876543210"));

        // Test tomorrow default-style schedule (without time or duration) & client upcomingWorkout sync
        String tomorrow = java.time.LocalDate.now().plusDays(1).toString();
        mockMvc.perform(post("/api/trainer/schedule")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"clientId\":\"" + user.getId() + "\",\"planId\":\"" + planId + "\",\"date\":\"" + tomorrow + "\"}"))
            .andExpect(status().isOk());

        // Test exercise & plan & video delete endpoints
        mockMvc.perform(post("/api/trainer/exercises/" + exId + "/delete")
                .session(trainerSession)
                .with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/trainer/plans/" + planId + "/delete")
                .session(trainerSession)
                .with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/trainer/videos")
                .session(trainerSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Competition\",\"muscleGroup\":\"Prep\",\"youtubeUrl\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
            .andExpect(status().isOk());

        // Watch route renders cleanly for authenticated client
        mockMvc.perform(get("/client/watch/" + java.util.UUID.randomUUID()).session(clientSession))
            .andExpect(status().isOk());

        // Client sees scheduled workout and exercises in /api/client/dashboard
        mockMvc.perform(get("/api/client/dashboard").session(clientSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.todayWorkout.title").value("Smoke Push Plan"))
            .andExpect(jsonPath("$.todayWorkout.exercises[0].name").value("Smoke Bench Press"))
            .andExpect(jsonPath("$.membership.active").value(true))
            .andExpect(jsonPath("$.schedule").isNotEmpty());
    }
}
