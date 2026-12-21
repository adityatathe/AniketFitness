package com.aniket.aniketfitness.Service;

import com.aniket.aniketfitness.model.Membership;
import com.aniket.aniketfitness.repository.MembershipRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Query service for client membership and assigned coach summaries. */
@Service
public class ClientDashboardQueryService {

    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final MembershipRepository memberships;
    private final JdbcTemplate jdbc;

    public ClientDashboardQueryService(MembershipRepository memberships, JdbcTemplate jdbc) {
        this.memberships = memberships;
        this.jdbc = jdbc;
    }

    public Map<String, Object> buildMembership(UUID userId, LocalDate today) {
        Membership membership = memberships.findTopByClientIdOrderByEndDateDesc(userId).orElse(null);
        boolean active = membership != null
            && membership.getStatus() == Membership.Status.ACTIVE
            && !membership.getEndDate().isBefore(today);

        Map<String, Object> map = new HashMap<>();
        map.put("active", active);
        if (active) {
            long daysLeft = ChronoUnit.DAYS.between(today, membership.getEndDate());
            map.put("planName", membership.getPlanName() != null ? membership.getPlanName() : "Active Plan");
            map.put("badge", "Active · " + daysLeft + "d left");
            map.put("daysLeft", daysLeft);
            map.put("endDateLabel", FULL_DATE.format(membership.getEndDate()));
            map.put("lastPaidLabel", membership.getLastPaidAt() != null ? FULL_DATE.format(membership.getLastPaidAt()) : "—");
            map.put("validUntilLabel", "Valid until " + FULL_DATE.format(membership.getEndDate()));
        } else {
            map.put("planName", "No Active Plan");
            map.put("badge", "Inactive");
            map.put("daysLeft", null);
            map.put("endDateLabel", null);
            map.put("lastPaidLabel", membership != null && membership.getLastPaidAt() != null ? FULL_DATE.format(membership.getLastPaidAt()) : "No payment");
            map.put("validUntilLabel", "Contact your coach to activate");
        }
        return map;
    }

    public Map<String, Object> buildCoach(byte[] uidBytes) {
        String coachName = "Aniket Singh";
        String coachHandle = "@fit_aniket0909";
        String coachEmail = "";
        String coachPhone = "";
        String coachAvatarUrl = null;
        try {
            List<Map<String, Object>> coaches = jdbc.queryForList(
                "SELECT BIN_TO_UUID(u.id) AS coach_id, u.display_name, u.email, u.phone_e164 FROM trainer_client tc " +
                "JOIN app_user u ON u.id = tc.trainer_id " +
                "WHERE tc.client_id = ? AND tc.status = 'ACTIVE' LIMIT 1",
                uidBytes
            );
            if (!coaches.isEmpty()) {
                Map<String, Object> row = coaches.get(0);
                if (row.get("display_name") != null) coachName = String.valueOf(row.get("display_name"));
                if (row.get("email") != null) coachEmail = String.valueOf(row.get("email"));
                if (row.get("phone_e164") != null) coachPhone = String.valueOf(row.get("phone_e164"));
                if (row.get("coach_id") != null) {
                    coachAvatarUrl = TrainerQueryService.resolveAvatarUrl(UUID.fromString(String.valueOf(row.get("coach_id"))));
                }
            }
        } catch (DataAccessException ignored) { }

        Map<String, Object> map = new HashMap<>();
        map.put("name", coachName);
        map.put("handle", coachHandle);
        map.put("email", coachEmail);
        map.put("phone", coachPhone);
        map.put("avatarUrl", coachAvatarUrl);
        map.put("initials", initials(coachName));
        return map;
    }

    private static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) return "CL";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }
}
