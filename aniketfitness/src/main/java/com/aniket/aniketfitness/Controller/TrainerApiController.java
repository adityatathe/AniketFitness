package com.aniket.aniketfitness.Controller;

import com.aniket.aniketfitness.Service.VideoService;
import com.aniket.aniketfitness.model.BodyMeasurement;
import com.aniket.aniketfitness.model.ClientAsset;
import com.aniket.aniketfitness.model.Membership;
import com.aniket.aniketfitness.model.TrainingVideo;
import com.aniket.aniketfitness.model.User;
import com.aniket.aniketfitness.repository.BodyMeasurementRepository;
import com.aniket.aniketfitness.repository.ClientAssetRepository;
import com.aniket.aniketfitness.repository.MembershipRepository;
import com.aniket.aniketfitness.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** JSON REST API serving session-isolated data and management actions for the Trainer/Admin dashboard. */
@RestController
@RequestMapping("/api/trainer")
public class TrainerApiController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_HEADER = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private final UserRepository users;
    private final MembershipRepository memberships;
    private final BodyMeasurementRepository measurements;
    private final ClientAssetRepository assets;
    private final VideoService videoService;
    private final JdbcTemplate jdbc;

    public TrainerApiController(
        UserRepository users,
        MembershipRepository memberships,
        BodyMeasurementRepository measurements,
        ClientAssetRepository assets,
        VideoService videoService,
        JdbcTemplate jdbc
    ) {
        this.users = users;
        this.memberships = memberships;
        this.measurements = measurements;
        this.assets = assets;
        this.videoService = videoService;
        this.jdbc = jdbc;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard(HttpServletRequest request) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Trainer authorization required"));
        }

        UUID staffId = staff.getId();
        byte[] staffBytes = toBytes(staffId);
        ZoneId zone = resolveZone(staff.getTimezone());
        ZonedDateTime now = ZonedDateTime.now(zone);
        LocalDate today = now.toLocalDate();

        HttpSession session = request.getSession(false);
        Object picObj = session == null ? null : session.getAttribute("loggedInUserPicture");
        String avatarUrl = picObj instanceof String s && !s.isBlank() ? s : null;

        Map<String, Object> userMap = new HashMap<>();
        userMap.put("id", staffId.toString());
        userMap.put("fullName", staff.getFullName() != null ? staff.getFullName() : "Coach");
        userMap.put("firstName", firstName(staff.getFullName()));
        userMap.put("email", staff.getEmail() != null ? staff.getEmail() : "");
        userMap.put("initials", initials(staff.getFullName()));
        userMap.put("avatarUrl", avatarUrl);
        userMap.put("role", staff.getRole().name());
        userMap.put("staffCode", "TR-" + staffId.toString().substring(0, 4).toUpperCase(Locale.ROOT));

        Map<String, Object> todayMap = new HashMap<>();
        todayMap.put("dateLabel", DATE_HEADER.format(today));
        todayMap.put("greeting", greetingFor(now.toLocalTime()));

        List<Map<String, Object>> clients = fetchClients(staff, staffBytes, today);
        List<Map<String, Object>> exercises = fetchExercises();
        List<Map<String, Object>> plans = fetchPlans(staff, staffBytes);
        List<Map<String, Object>> schedule = fetchSchedule(staff, staffBytes);
        List<Map<String, Object>> recentSessions = fetchRecentSessions(staff, staffBytes);
        List<Map<String, Object>> videos = fetchTrainerVideos(staffId);

        long assignedCount = clients.stream().filter(c -> Boolean.TRUE.equals(c.get("assigned"))).count();
        long activeMembershipCount = clients.stream().filter(c -> Boolean.TRUE.equals(c.get("membershipActive"))).count();
        long todaySessionCount = schedule.stream().filter(s -> isTrue(s.get("isToday"))).count();
        long completedTodayCount = schedule.stream()
            .filter(s -> isTrue(s.get("isToday")) && "PRESENT".equals(s.get("status")))
            .count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalClients", clients.size());
        stats.put("assignedClients", assignedCount);
        stats.put("activeMemberships", activeMembershipCount);
        stats.put("todaySessions", todaySessionCount);
        stats.put("completedToday", completedTodayCount);
        stats.put("totalPlans", plans.size());
        stats.put("totalExercises", exercises.size());
        stats.put("totalVideos", videos.size());

        Map<String, Object> response = new HashMap<>();
        response.put("user", userMap);
        response.put("today", todayMap);
        response.put("stats", stats);
        response.put("clients", clients);
        response.put("exercises", exercises);
        response.put("plans", plans);
        response.put("schedule", schedule);
        response.put("recentSessions", recentSessions);
        response.put("videos", videos);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/clients/{clientId}")
    public ResponseEntity<Map<String, Object>> getClientDetail(
        @PathVariable UUID clientId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        User client = users.findById(clientId).orElse(null);
        if (client == null || client.getRole() != User.Role.CLIENT) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Client not found."));
        }

        byte[] cidBytes = toBytes(clientId);
        LocalDate today = LocalDate.now(IST);
        DateTimeFormatter fmt = SHORT_DATE.withZone(IST);

        Map<String, Object> profile = new HashMap<>();
        profile.put("id", client.getId().toString());
        profile.put("fullName", client.getFullName());
        profile.put("email", client.getEmail());
        profile.put("phone", client.getPhone() != null ? client.getPhone() : "");
        profile.put("age", client.getAge());
        profile.put("memberCode", "AF-" + client.getId().toString().substring(0, 4).toUpperCase(Locale.ROOT));

        try {
            List<Map<String, Object>> profRows = jdbc.queryForList(
                "SELECT height_cm, sex, goals, medical_notes FROM client_profile WHERE user_id = ? LIMIT 1",
                cidBytes
            );
            if (!profRows.isEmpty()) {
                profile.put("heightCm", profRows.get(0).get("height_cm"));
                profile.put("sex", profRows.get(0).get("sex"));
                profile.put("goals", profRows.get(0).get("goals"));
                profile.put("medicalNotes", profRows.get(0).get("medical_notes"));
            }
        } catch (DataAccessException ignored) { }

        Membership m = memberships.findTopByClientIdOrderByEndDateDesc(clientId).orElse(null);
        boolean active = m != null && m.getStatus() == Membership.Status.ACTIVE && !m.getEndDate().isBefore(today);
        Map<String, Object> membershipMap = new HashMap<>();
        membershipMap.put("active", active);
        membershipMap.put("planName", active ? m.getPlanName() : "No Active Plan");
        membershipMap.put("validUntil", m != null && m.getEndDate() != null ? FULL_DATE.format(m.getEndDate()) : "—");
        membershipMap.put("daysLeft", active ? ChronoUnit.DAYS.between(today, m.getEndDate()) : 0);

        List<BodyMeasurement> allMeas = measurements.findByClientIdOrderByMeasuredAtDesc(clientId);
        List<Map<String, Object>> measList = new ArrayList<>();
        for (BodyMeasurement bm : allMeas) {
            if (bm.getChestCm() == null && bm.getWaistCm() == null && bm.getArmsCm() == null
                && bm.getHipsCm() == null && bm.getThighsCm() == null) {
                continue;
            }
            Map<String, Object> row = new HashMap<>();
            row.put("id", bm.getId().toString());
            row.put("weightKg", bm.getWeightKg());
            row.put("chestCm", bm.getChestCm());
            row.put("waistCm", bm.getWaistCm());
            row.put("armsCm", bm.getArmsCm());
            row.put("hipsCm", bm.getHipsCm());
            row.put("thighsCm", bm.getThighsCm());
            row.put("notes", bm.getNotes() != null ? bm.getNotes() : "");
            row.put("dateLabel", FULL_DATE.withZone(IST).format(bm.getMeasuredAt()));
            measList.add(row);
        }

        List<BodyMeasurement> weightEntries = allMeas.stream().filter(bm -> bm.getWeightKg() != null).toList();
        BigDecimal currentWeight = weightEntries.isEmpty() ? null : weightEntries.get(0).getWeightKg();
        BigDecimal startingWeight = weightEntries.isEmpty() ? null : weightEntries.get(weightEntries.size() - 1).getWeightKg();
        BigDecimal weightDelta = (currentWeight != null && startingWeight != null)
            ? currentWeight.subtract(startingWeight) : null;

        List<BodyMeasurement> chrono = new ArrayList<>(weightEntries);
        Collections.reverse(chrono);
        if (chrono.size() > 8) chrono = chrono.subList(chrono.size() - 8, chrono.size());
        List<Map<String, Object>> weightHistory = new ArrayList<>();
        for (BodyMeasurement bm : chrono) {
            weightHistory.add(Map.of(
                "id", bm.getId().toString(),
                "weightKg", bm.getWeightKg(),
                "dateLabel", fmt.format(bm.getMeasuredAt())
            ));
        }

        int totalSessions = 0;
        long totalVolumeKg = 0L;
        int monthAttendanceDays = 0;
        try {
            Number sessCnt = jdbc.queryForObject("SELECT COUNT(*) FROM workout_session WHERE client_id = ?", Number.class, cidBytes);
            totalSessions = sessCnt == null ? 0 : sessCnt.intValue();
            Number vol = jdbc.queryForObject(
                "SELECT COALESCE(ROUND(SUM(es.weight_kg * es.reps)), 0) FROM exercise_set es " +
                "JOIN workout_session s ON s.id = es.session_id WHERE s.client_id = ?",
                Number.class, cidBytes
            );
            totalVolumeKg = vol == null ? 0L : vol.longValue();
            Number monthAtt = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT DATE(started_at)) FROM workout_session " +
                "WHERE client_id = ? AND YEAR(started_at) = YEAR(CURDATE()) AND MONTH(started_at) = MONTH(CURDATE())",
                Number.class, cidBytes
            );
            monthAttendanceDays = monthAtt == null ? 0 : monthAtt.intValue();
        } catch (DataAccessException ignored) { }

        int daysElapsed = Math.max(1, today.getDayOfMonth());
        int attendancePct = (int) Math.min(100, Math.round((monthAttendanceDays * 100.0) / daysElapsed));

        Map<String, Object> analyticsMap = new HashMap<>();
        analyticsMap.put("totalSessions", totalSessions);
        analyticsMap.put("totalVolumeKg", totalVolumeKg);
        analyticsMap.put("monthAttendanceDays", monthAttendanceDays);
        analyticsMap.put("daysElapsedInMonth", daysElapsed);
        analyticsMap.put("attendancePct", attendancePct);
        analyticsMap.put("currentWeightKg", currentWeight);
        analyticsMap.put("weightDeltaKg", weightDelta);
        analyticsMap.put("weightHistory", weightHistory);

        List<Map<String, Object>> sessions = Collections.emptyList();
        try {
            sessions = jdbc.queryForList(
                "SELECT BIN_TO_UUID(s.id) AS sessionId, COALESCE(wp.title, 'Workout Session') AS title, " +
                "DATE_FORMAT(s.started_at, '%d %b, %Y') AS dateLabel, " +
                "COUNT(DISTINCT es.exercise_id) AS exerciseCount, COUNT(es.id) AS totalSets, " +
                "COALESCE(ROUND(SUM(es.weight_kg * es.reps)), 0) AS totalVolumeKg " +
                "FROM workout_session s LEFT JOIN workout_plan wp ON wp.id = s.plan_id " +
                "LEFT JOIN exercise_set es ON es.session_id = s.id " +
                "WHERE s.client_id = ? GROUP BY s.id, wp.title, s.started_at ORDER BY s.started_at DESC LIMIT 12",
                cidBytes
            );
        } catch (DataAccessException ignored) { }

        List<Map<String, Object>> photos = new ArrayList<>();
        for (ClientAsset a : assets.findByClientIdAndAssetTypeOrderByCreatedAtDesc(clientId, ClientAsset.AssetType.PROGRESS_PHOTO)) {
            photos.add(Map.of(
                "id", a.getId().toString(),
                "label", a.getDescription() != null ? a.getDescription() : a.getOriginalName(),
                "dateLabel", FULL_DATE.withZone(IST).format(a.getCreatedAt()),
                "downloadUrl", "/api/trainer/clients/" + clientId + "/assets/" + a.getId() + "/download"
            ));
        }

        List<Map<String, Object>> reports = new ArrayList<>();
        for (ClientAsset a : assets.findByClientIdAndAssetTypeOrderByCreatedAtDesc(clientId, ClientAsset.AssetType.HEALTH_REPORT)) {
            reports.add(Map.of(
                "id", a.getId().toString(),
                "label", a.getDescription() != null ? a.getDescription() : a.getOriginalName(),
                "fileName", a.getOriginalName() != null ? a.getOriginalName() : "report",
                "dateLabel", FULL_DATE.withZone(IST).format(a.getCreatedAt()),
                "downloadUrl", "/api/trainer/clients/" + clientId + "/assets/" + a.getId() + "/download"
            ));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("profile", profile);
        result.put("membership", membershipMap);
        result.put("analytics", analyticsMap);
        result.put("measurements", measList);
        result.put("sessions", sessions);
        result.put("photos", photos);
        result.put("reports", reports);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/clients/{clientId}/assets/{assetId}/download")
    public ResponseEntity<Resource> downloadClientAsset(
        @PathVariable UUID clientId,
        @PathVariable UUID assetId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        ClientAsset asset = assets.findByIdAndClientId(assetId, clientId).orElse(null);
        if (asset == null) return ResponseEntity.notFound().build();
        Path path = Paths.get(asset.getObjectKey());
        if (!Files.exists(path)) return ResponseEntity.notFound().build();
        MediaType type = MediaType.APPLICATION_OCTET_STREAM;
        try { type = MediaType.parseMediaType(asset.getMimeType()); } catch (Exception ignored) { }
        return ResponseEntity.ok()
            .contentType(type)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + (asset.getOriginalName() == null ? "file" : asset.getOriginalName()) + "\"")
            .body(new FileSystemResource(path));
    }

    @PostMapping("/clients/{clientId}/assign")
    public ResponseEntity<Map<String, Object>> assignClient(
        @PathVariable UUID clientId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        User client = users.findById(clientId).orElse(null);
        if (client == null || client.getRole() != User.Role.CLIENT) {
            return ResponseEntity.badRequest().body(Map.of("message", "Client account not found."));
        }
        try {
            jdbc.update(
                "INSERT INTO trainer_client (trainer_id, client_id, status, started_at) VALUES (?, ?, 'ACTIVE', CURDATE()) " +
                "ON DUPLICATE KEY UPDATE status = 'ACTIVE', ended_at = NULL",
                toBytes(staff.getId()), toBytes(clientId)
            );
            return ResponseEntity.ok(Map.of("message", client.getFullName() + " assigned to you."));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not assign client."));
        }
    }

    @PostMapping("/clients/{clientId}/membership")
    public ResponseEntity<Map<String, Object>> updateMembership(
        @PathVariable UUID clientId,
        @RequestBody(required = false) Map<String, Object> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        User client = users.findById(clientId).orElse(null);
        if (client == null || client.getRole() != User.Role.CLIENT) {
            return ResponseEntity.badRequest().body(Map.of("message", "Client account not found."));
        }

        String action = body != null && body.get("action") != null ? String.valueOf(body.get("action")) : "ACTIVATE";
        LocalDate today = LocalDate.now(IST);

        if ("DEACTIVATE".equalsIgnoreCase(action)) {
            Membership current = memberships.findTopByClientIdOrderByEndDateDesc(clientId).orElse(null);
            if (current != null) {
                current.setStatus(Membership.Status.INACTIVE);
                memberships.save(current);
            }
            return ResponseEntity.ok(Map.of("message", "Membership deactivated for " + client.getFullName()));
        }

        int days = 30;
        if (body != null && body.get("days") != null) {
            try {
                days = Math.max(1, Math.min(365, Integer.parseInt(String.valueOf(body.get("days")))));
            } catch (NumberFormatException ignored) { }
        }
        String planName = body != null && body.get("planName") != null && !String.valueOf(body.get("planName")).isBlank()
            ? String.valueOf(body.get("planName")).trim()
            : "Monthly Membership";

        Membership m = memberships.findTopByClientIdOrderByEndDateDesc(clientId).orElse(new Membership());
        m.setClientId(clientId);
        m.setPlanName(planName);
        LocalDate start = (m.getStatus() == Membership.Status.ACTIVE && m.getEndDate() != null && !m.getEndDate().isBefore(today))
            ? m.getStartDate()
            : today;
        LocalDate end = (m.getStatus() == Membership.Status.ACTIVE && m.getEndDate() != null && !m.getEndDate().isBefore(today))
            ? m.getEndDate().plusDays(days)
            : today.plusDays(days);
        m.setStartDate(start);
        m.setEndDate(end);
        m.setLastPaidAt(today);
        m.setStatus(Membership.Status.ACTIVE);
        memberships.save(m);

        try {
            jdbc.update(
                "INSERT INTO app_notification (id, user_id, kind, title, body, target_url) VALUES (?, ?, 'SYSTEM', ?, ?, ?)",
                toBytes(UUID.randomUUID()),
                toBytes(clientId),
                "Membership Activated",
                planName + " active until " + FULL_DATE.format(end),
                "/client/profile"
            );
        } catch (DataAccessException ignored) { }

        return ResponseEntity.ok(Map.of("message", planName + " activated for " + client.getFullName()));
    }

    @PostMapping("/exercises")
    @Transactional
    public ResponseEntity<Map<String, Object>> createExercise(
        @RequestBody Map<String, String> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        String name = body != null && body.get("name") != null ? body.get("name").trim() : "";
        String muscleGroup = body != null && body.get("muscleGroup") != null ? body.get("muscleGroup").trim() : "";
        String equipment = body != null && body.get("equipment") != null ? body.get("equipment").trim() : "";
        if (name.length() < 2 || name.length() > 120) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter a valid exercise name."));
        }
        if (muscleGroup.isEmpty() || muscleGroup.length() > 60) {
            return ResponseEntity.badRequest().body(Map.of("message", "Select or enter a muscle group."));
        }
        try {
            UUID id = UUID.randomUUID();
            byte[] exBytes = toBytes(id);
            byte[] staffBytes = toBytes(staff.getId());
            jdbc.update(
                "INSERT INTO exercise (id, name, muscle_group, equipment, is_active, created_by) VALUES (?, ?, ?, ?, TRUE, ?)",
                exBytes, name, muscleGroup, equipment.isEmpty() ? null : equipment, staffBytes
            );

            // Also create a matching ready-to-schedule workout plan so it appears in Workout Plan lists
            UUID planId = UUID.randomUUID();
            byte[] planBytes = toBytes(planId);
            jdbc.update(
                "INSERT INTO workout_plan (id, trainer_id, client_id, title, notes, is_template, is_active) VALUES (?, ?, NULL, ?, ?, TRUE, TRUE)",
                planBytes, staffBytes, name, muscleGroup + (equipment.isEmpty() ? "" : " · " + equipment)
            );
            jdbc.update(
                "INSERT INTO workout_plan_exercise (id, plan_id, exercise_id, sort_order, target_sets, target_reps, rest_seconds) " +
                "VALUES (?, ?, ?, 1, 3, '8-12', 90)",
                toBytes(UUID.randomUUID()), planBytes, exBytes
            );

            return ResponseEntity.ok(Map.of(
                "message", "Exercise added & added to Workout Plans: " + name,
                "id", id.toString(),
                "planId", planId.toString()
            ));
        } catch (DataAccessException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", "Exercise already exists in that muscle group."));
        }
    }

    @PostMapping("/exercises/{exerciseId}/delete")
    public ResponseEntity<Map<String, Object>> deleteExercise(
        @PathVariable UUID exerciseId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        try {
            jdbc.update("UPDATE exercise SET is_active = FALSE WHERE id = ?", toBytes(exerciseId));
            return ResponseEntity.ok(Map.of("message", "Exercise removed."));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not delete exercise."));
        }
    }

    @PostMapping("/plans/{planId}/delete")
    public ResponseEntity<Map<String, Object>> deletePlan(
        @PathVariable UUID planId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        try {
            if (staff.getRole() == User.Role.ADMIN) {
                jdbc.update("UPDATE workout_plan SET is_active = FALSE WHERE id = ?", toBytes(planId));
            } else {
                jdbc.update("UPDATE workout_plan SET is_active = FALSE WHERE id = ? AND trainer_id = ?", toBytes(planId), toBytes(staff.getId()));
            }
            return ResponseEntity.ok(Map.of("message", "Workout plan deleted."));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not delete plan."));
        }
    }

    @PostMapping("/plans")
    @Transactional
    public ResponseEntity<Map<String, Object>> createPlan(
        @RequestBody CreatePlanRequest payload,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        if (payload == null || payload.title() == null || payload.title().trim().length() < 2) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter a workout plan title."));
        }
        if (payload.exercises() == null || payload.exercises().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Add at least one exercise to the workout plan."));
        }

        UUID planId = UUID.randomUUID();
        byte[] planBytes = toBytes(planId);
        byte[] clientBytes = parseUuidBytes(payload.clientId());

        jdbc.update(
            "INSERT INTO workout_plan (id, trainer_id, client_id, title, notes, is_template, is_active) VALUES (?, ?, ?, ?, ?, ?, TRUE)",
            planBytes,
            toBytes(staff.getId()),
            clientBytes,
            payload.title().trim(),
            payload.notes() != null && !payload.notes().isBlank() ? payload.notes().trim() : null,
            clientBytes == null
        );

        int order = 1;
        for (PlanExerciseInput ex : payload.exercises()) {
            byte[] exBytes = parseUuidBytes(ex.exerciseId());
            if (exBytes == null) continue;
            int sets = Math.max(1, Math.min(50, ex.targetSets() > 0 ? ex.targetSets() : 3));
            String reps = (ex.targetReps() != null && !ex.targetReps().isBlank()) ? ex.targetReps().trim() : "8-12";
            if (reps.length() > 30) reps = reps.substring(0, 30);
            int rest = Math.max(0, Math.min(3600, ex.restSeconds() >= 0 ? ex.restSeconds() : 90));
            String notes = (ex.coachNotes() != null && !ex.coachNotes().isBlank()) ? ex.coachNotes().trim() : null;

            jdbc.update(
                "INSERT INTO workout_plan_exercise (id, plan_id, exercise_id, sort_order, target_sets, target_reps, rest_seconds, coach_notes) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                toBytes(UUID.randomUUID()), planBytes, exBytes, order++, sets, reps, rest, notes
            );
        }

        return ResponseEntity.ok(Map.of("message", "Workout plan created: " + payload.title().trim(), "planId", planId.toString()));
    }

    @PostMapping("/schedule")
    public ResponseEntity<Map<String, Object>> scheduleWorkout(
        @RequestBody Map<String, Object> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        if (body == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Schedule details required."));
        }

        UUID clientId = parseUuid(String.valueOf(body.get("clientId")));
        byte[] clientBytes = clientId != null ? toBytes(clientId) : null;
        byte[] planBytes = parseUuidBytes(body.get("planId") != null ? String.valueOf(body.get("planId")) : null);
        if (clientBytes == null || planBytes == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Select both a client and a workout plan."));
        }

        String dateStr = body.get("date") != null && !String.valueOf(body.get("date")).isBlank()
            ? String.valueOf(body.get("date")).trim()
            : LocalDate.now(IST).plusDays(1).toString();
        String timeStr = body.get("time") != null && !String.valueOf(body.get("time")).isBlank()
            ? String.valueOf(body.get("time")).trim()
            : "07:00";
        LocalDateTime scheduledAt;
        try {
            scheduledAt = LocalDateTime.of(LocalDate.parse(dateStr), LocalTime.parse(timeStr));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter a valid date."));
        }

        int durationMin = 45;
        if (body.get("durationMin") != null && !String.valueOf(body.get("durationMin")).isBlank()) {
            try {
                durationMin = Math.max(5, Math.min(300, Integer.parseInt(String.valueOf(body.get("durationMin")))));
            } catch (NumberFormatException ignored) { }
        }
        String note = body.get("trainerNote") != null ? String.valueOf(body.get("trainerNote")).trim() : "";

        try {
            // Ensure client is linked in trainer_client
            jdbc.update(
                "INSERT INTO trainer_client (trainer_id, client_id, status, started_at) VALUES (?, ?, 'ACTIVE', CURDATE()) " +
                "ON DUPLICATE KEY UPDATE status = 'ACTIVE'",
                toBytes(staff.getId()), clientBytes
            );

            UUID scheduleId = UUID.randomUUID();
            jdbc.update(
                "INSERT INTO workout_schedule (id, trainer_id, client_id, plan_id, scheduled_at, duration_min, status, trainer_note) " +
                "VALUES (?, ?, ?, ?, ?, ?, 'SCHEDULED', ?)",
                toBytes(scheduleId), toBytes(staff.getId()), clientBytes, planBytes, scheduledAt, durationMin,
                note.isEmpty() ? null : note
            );

            jdbc.update(
                "INSERT INTO app_notification (id, user_id, kind, title, body, target_url) VALUES (?, ?, 'WORKOUT', ?, ?, ?)",
                toBytes(UUID.randomUUID()),
                clientBytes,
                "New Workout Scheduled",
                "Coach " + staff.getFullName() + " scheduled a workout for " + dateStr,
                "/client/workout-schedule"
            );
            return ResponseEntity.ok(Map.of("message", "Workout scheduled for " + dateStr + "!", "scheduleId", scheduleId.toString()));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not schedule workout."));
        }
    }

    @PostMapping("/schedule/{scheduleId}/attendance")
    @Transactional
    public ResponseEntity<Map<String, Object>> markAttendance(
        @PathVariable UUID scheduleId,
        @RequestBody Map<String, String> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        String rawStatus = body != null && body.get("status") != null ? body.get("status").toUpperCase(Locale.ROOT) : "PRESENT";
        String safeStatus = switch (rawStatus) {
            case "PRESENT", "ABSENT", "CANCELLED", "SCHEDULED" -> rawStatus;
            default -> "PRESENT";
        };
        byte[] scheduleBytes = toBytes(scheduleId);

        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT client_id FROM workout_schedule WHERE id = ? LIMIT 1",
            scheduleBytes
        );
        if (rows.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Scheduled session not found."));
        }
        byte[] clientBytes = (byte[]) rows.get(0).get("client_id");

        jdbc.update("UPDATE workout_schedule SET status = ? WHERE id = ?", safeStatus, scheduleBytes);
        jdbc.update(
            "INSERT INTO attendance_record (id, schedule_id, client_id, status, marked_by, responded_at) " +
            "VALUES (?, ?, ?, ?, ?, NOW(6)) " +
            "ON DUPLICATE KEY UPDATE status = VALUES(status), marked_by = VALUES(marked_by), responded_at = NOW(6)",
            toBytes(UUID.randomUUID()), scheduleBytes, clientBytes, safeStatus, toBytes(staff.getId())
        );

        return ResponseEntity.ok(Map.of("message", "Attendance marked as " + safeStatus));
    }

    @PostMapping("/videos")
    public ResponseEntity<Map<String, Object>> addVideo(
        @RequestBody Map<String, String> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        String title = body != null ? body.get("title") : null;
        String muscleGroup = body != null ? body.get("muscleGroup") : null;
        String youtubeUrl = body != null ? body.get("youtubeUrl") : null;
        try {
            videoService.addVideo(staff.getId(), title, muscleGroup, youtubeUrl);
            return ResponseEntity.ok(Map.of("message", "YouTube video added to your library."));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/videos/{videoId}/delete")
    @Transactional
    public ResponseEntity<Map<String, Object>> deleteVideo(
        @PathVariable UUID videoId,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        try {
            byte[] videoBytes = toBytes(videoId);
            int updated = staff.getRole() == User.Role.ADMIN
                ? jdbc.update("UPDATE training_video SET is_active = FALSE WHERE id = ?", videoBytes)
                : jdbc.update("UPDATE training_video SET is_active = FALSE WHERE id = ? AND trainer_id = ?", videoBytes, toBytes(staff.getId()));
            if (updated == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Video not found."));
            }
            jdbc.update("UPDATE shared_video_access SET revoked_at = NOW(6) WHERE video_id = ? AND revoked_at IS NULL", videoBytes);
            return ResponseEntity.ok(Map.of("message", "Video deleted from library."));
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not delete video."));
        }
    }

    @PostMapping("/videos/{videoId}/share")
    public ResponseEntity<Map<String, Object>> shareVideo(
        @PathVariable UUID videoId,
        @RequestBody Map<String, String> body,
        HttpServletRequest request
    ) {
        User staff = requireStaff(request);
        if (staff == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Trainer authorization required."));
        }
        UUID clientId = parseUuid(body != null ? body.get("clientId") : null);
        if (clientId == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Select a client to share this video with."));
        }
        try {
            // Auto-link trainer-client if not yet linked so sharing works seamlessly
            if (staff.getRole() == User.Role.TRAINER) {
                jdbc.update(
                    "INSERT INTO trainer_client (trainer_id, client_id, status, started_at) VALUES (?, ?, 'ACTIVE', CURDATE()) " +
                    "ON DUPLICATE KEY UPDATE status = 'ACTIVE'",
                    toBytes(staff.getId()), toBytes(clientId)
                );
            }
            videoService.shareVideo(staff.getId(), videoId, clientId);
            return ResponseEntity.ok(Map.of("message", "Video shared for 24 hours!"));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    private List<Map<String, Object>> fetchClients(User staff, byte[] staffBytes, LocalDate today) {
        List<Map<String, Object>> list = new ArrayList<>();
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT BIN_TO_UUID(u.id) AS id, u.display_name AS fullName, u.email, " +
                "COALESCE(u.phone_e164, '') AS phone, u.age, " +
                "COALESCE(cp.medical_notes, '') AS medicalNotes, COALESCE(cp.sex, '') AS sex, " +
                "EXISTS(SELECT 1 FROM trainer_client tc WHERE tc.trainer_id = ? AND tc.client_id = u.id AND tc.status = 'ACTIVE') AS assigned, " +
                "(SELECT COUNT(*) FROM workout_session ws WHERE ws.client_id = u.id) AS totalSessions " +
                "FROM app_user u " +
                "LEFT JOIN client_profile cp ON cp.user_id = u.id " +
                "WHERE u.role = 'CLIENT' AND u.status = 'ACTIVE' AND u.deleted_at IS NULL " +
                "ORDER BY assigned DESC, u.display_name ASC",
                staffBytes
            );
            for (Map<String, Object> r : rows) {
                UUID cid = UUID.fromString(String.valueOf(r.get("id")));
                Membership m = memberships.findTopByClientIdOrderByEndDateDesc(cid).orElse(null);
                boolean active = m != null && m.getStatus() == Membership.Status.ACTIVE && !m.getEndDate().isBefore(today);

                Map<String, Object> item = new HashMap<>(r);
                item.put("initials", initials(String.valueOf(r.get("fullName"))));
                item.put("memberCode", "AF-" + cid.toString().substring(0, 4).toUpperCase(Locale.ROOT));
                item.put("assigned", isTrue(r.get("assigned")));
                item.put("membershipActive", active);
                item.put("membershipPlan", active ? m.getPlanName() : "Inactive");
                item.put("membershipDaysLeft", active ? ChronoUnit.DAYS.between(today, m.getEndDate()) : 0);

                List<ClientAsset> clientReports = assets.findByClientIdAndAssetTypeOrderByCreatedAtDesc(
                    cid, ClientAsset.AssetType.HEALTH_REPORT
                );
                List<ClientAsset> clientPhotos = assets.findByClientIdAndAssetTypeOrderByCreatedAtDesc(
                    cid, ClientAsset.AssetType.PROGRESS_PHOTO
                );
                item.put("reportCount", clientReports.size());
                item.put("photoCount", clientPhotos.size());
                if (!clientReports.isEmpty()) {
                    ClientAsset latest = clientReports.get(0);
                    String note = latest.getDescription() != null && !latest.getDescription().isBlank()
                        ? latest.getDescription()
                        : latest.getOriginalName();
                    item.put("latestReportNote", note);
                    item.put("latestReportDate", SHORT_DATE.withZone(IST).format(latest.getCreatedAt()));
                } else {
                    item.put("latestReportNote", "");
                    item.put("latestReportDate", "");
                }
                list.add(item);
            }
        } catch (DataAccessException ignored) { }
        return list;
    }

    private List<Map<String, Object>> fetchExercises() {
        try {
            return jdbc.queryForList(
                "SELECT BIN_TO_UUID(id) AS id, name, muscle_group AS muscleGroup, COALESCE(equipment, '') AS equipment " +
                "FROM exercise WHERE is_active = TRUE ORDER BY muscle_group, name"
            );
        } catch (DataAccessException ex) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> fetchPlans(User staff, byte[] staffBytes) {
        try {
            String sql = staff.getRole() == User.Role.ADMIN
                ? "SELECT BIN_TO_UUID(wp.id) AS id, wp.title, COALESCE(wp.notes, '') AS notes, " +
                  "COALESCE(u.display_name, 'Template') AS clientName, " +
                  "(SELECT COUNT(*) FROM workout_plan_exercise wpe WHERE wpe.plan_id = wp.id) AS exerciseCount " +
                  "FROM workout_plan wp LEFT JOIN app_user u ON u.id = wp.client_id " +
                  "WHERE wp.is_active = TRUE ORDER BY wp.updated_at DESC"
                : "SELECT BIN_TO_UUID(wp.id) AS id, wp.title, COALESCE(wp.notes, '') AS notes, " +
                  "COALESCE(u.display_name, 'Template') AS clientName, " +
                  "(SELECT COUNT(*) FROM workout_plan_exercise wpe WHERE wpe.plan_id = wp.id) AS exerciseCount " +
                  "FROM workout_plan wp LEFT JOIN app_user u ON u.id = wp.client_id " +
                  "WHERE wp.trainer_id = ? AND wp.is_active = TRUE ORDER BY wp.updated_at DESC";
            return staff.getRole() == User.Role.ADMIN
                ? jdbc.queryForList(sql)
                : jdbc.queryForList(sql, staffBytes);
        } catch (DataAccessException ex) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> fetchSchedule(User staff, byte[] staffBytes) {
        try {
            String filter = staff.getRole() == User.Role.ADMIN ? "" : "ws.trainer_id = ? AND ";
            String sql =
                "SELECT BIN_TO_UUID(ws.id) AS scheduleId, BIN_TO_UUID(ws.client_id) AS clientId, " +
                "u.display_name AS clientName, COALESCE(wp.title, 'Assigned Workout') AS planTitle, " +
                "DATE_FORMAT(ws.scheduled_at, '%a, %b %e') AS dateLabel, " +
                "TRIM(DATE_FORMAT(ws.scheduled_at, '%l:%i %p')) AS timeLabel, " +
                "COALESCE(ws.duration_min, 45) AS durationMin, ws.status, " +
                "COALESCE(ws.client_note, '') AS clientNote, " +
                "(DATE(ws.scheduled_at) = CURDATE()) AS isToday " +
                "FROM workout_schedule ws " +
                "JOIN app_user u ON u.id = ws.client_id " +
                "LEFT JOIN workout_plan wp ON wp.id = ws.plan_id " +
                "WHERE " + filter + "ws.scheduled_at >= DATE_SUB(CURDATE(), INTERVAL 1 DAY) " +
                "ORDER BY ws.scheduled_at ASC LIMIT 40";
            return staff.getRole() == User.Role.ADMIN
                ? jdbc.queryForList(sql)
                : jdbc.queryForList(sql, staffBytes);
        } catch (DataAccessException ex) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> fetchRecentSessions(User staff, byte[] staffBytes) {
        try {
            String where = staff.getRole() == User.Role.ADMIN
                ? ""
                : "WHERE EXISTS (SELECT 1 FROM trainer_client tc WHERE tc.trainer_id = ? AND tc.client_id = s.client_id AND tc.status = 'ACTIVE') ";
            String sql =
                "SELECT BIN_TO_UUID(s.id) AS sessionId, u.display_name AS clientName, " +
                "COALESCE(wp.title, 'Workout Session') AS title, " +
                "DATE_FORMAT(s.started_at, '%d %b, %l:%i %p') AS dateLabel, " +
                "COUNT(es.id) AS totalSets, COALESCE(ROUND(SUM(es.weight_kg * es.reps)), 0) AS totalVolumeKg " +
                "FROM workout_session s " +
                "JOIN app_user u ON u.id = s.client_id " +
                "LEFT JOIN workout_plan wp ON wp.id = s.plan_id " +
                "LEFT JOIN exercise_set es ON es.session_id = s.id " +
                where +
                "GROUP BY s.id, u.display_name, wp.title, s.started_at " +
                "ORDER BY s.started_at DESC LIMIT 12";
            return staff.getRole() == User.Role.ADMIN
                ? jdbc.queryForList(sql)
                : jdbc.queryForList(sql, staffBytes);
        } catch (DataAccessException ex) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> fetchTrainerVideos(UUID staffId) {
        try {
            List<TrainingVideo> list = videoService.getTrainerVideos(staffId);
            List<Map<String, Object>> out = new ArrayList<>();
            for (TrainingVideo v : list) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", v.getId().toString());
                m.put("title", v.getTitle());
                m.put("muscleGroup", v.getMuscleGroup() != null ? v.getMuscleGroup() : "Training");
                m.put("youtubeVideoId", v.getYoutubeVideoId());
                out.add(m);
            }
            return out;
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    private User requireStaff(HttpServletRequest request) {
        UUID uid = DashboardController.sessionUserId(request);
        if (uid == null) return null;
        User user = users.findById(uid).orElse(null);
        if (user == null || user.getStatus() != User.Status.ACTIVE) return null;
        if (user.getRole() != User.Role.TRAINER && user.getRole() != User.Role.ADMIN) return null;
        return user;
    }

    private static boolean isTrue(Object val) {
        if (val instanceof Boolean b) return b;
        if (val instanceof Number n) return n.intValue() != 0;
        return "true".equalsIgnoreCase(String.valueOf(val));
    }

    private static ZoneId resolveZone(String tz) {
        try { return (tz != null && !tz.isBlank()) ? ZoneId.of(tz) : IST; }
        catch (Exception ex) { return IST; }
    }

    private static String greetingFor(LocalTime time) {
        int h = time.getHour();
        if (h < 12) return "Good morning";
        if (h < 17) return "Good afternoon";
        return "Good evening";
    }

    private static String firstName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Coach";
        String trimmed = fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "TR";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try { return UUID.fromString(raw.trim()); } catch (IllegalArgumentException ex) { return null; }
    }

    private static byte[] parseUuidBytes(String raw) {
        UUID u = parseUuid(raw);
        return u != null ? toBytes(u) : null;
    }

    private static byte[] toBytes(UUID uuid) {
        ByteBuffer buf = ByteBuffer.wrap(new byte[16]);
        buf.putLong(uuid.getMostSignificantBits());
        buf.putLong(uuid.getLeastSignificantBits());
        return buf.array();
    }

    public record CreatePlanRequest(String title, String notes, String clientId, List<PlanExerciseInput> exercises) { }
    public record PlanExerciseInput(String exerciseId, int targetSets, String targetReps, int restSeconds, String coachNotes) { }
}
