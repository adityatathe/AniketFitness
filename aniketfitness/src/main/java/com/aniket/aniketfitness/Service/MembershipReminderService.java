package com.aniket.aniketfitness.Service;

import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Sends daily 8:00 AM IST membership renewal reminders (in-app + Web Push)
 * when a member's active plan has 5 days down to 0 days remaining, including
 * on the exact expiration date.
 */
@Service
public class MembershipReminderService {

    private static final Logger log = LoggerFactory.getLogger(MembershipReminderService.class);
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final JdbcTemplate jdbc;
    private final WebPushService webPushService;

    public MembershipReminderService(JdbcTemplate jdbc, WebPushService webPushService) {
        this.jdbc = jdbc;
        this.webPushService = webPushService;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Kolkata")
    public int sendDailyMembershipReminders() {
        return sendRemindersForDate(LocalDate.now(IST));
    }

    public int sendRemindersForDate(LocalDate today) {
        LocalDate maxEnd = today.plusDays(5);
        int sent = 0;
        try {
            List<Map<String, Object>> dueRows = jdbc.queryForList(
                "SELECT cm.client_id, cm.plan_name, cm.end_date " +
                "FROM client_membership cm " +
                "WHERE cm.status = 'ACTIVE' AND cm.end_date >= ? AND cm.end_date <= ?",
                java.sql.Date.valueOf(today),
                java.sql.Date.valueOf(maxEnd)
            );
            for (Map<String, Object> row : dueRows) {
                byte[] cidBytes = (byte[]) row.get("client_id");
                if (cidBytes == null) continue;
                UUID clientId = fromBytes(cidBytes);
                LocalDate endDate = ((java.sql.Date) row.get("end_date")).toLocalDate();
                long daysLeft = ChronoUnit.DAYS.between(today, endDate);
                String dateLabel = DATE_FMT.format(endDate);

                String title = daysLeft == 0
                    ? "Membership Expires Today"
                    : "Membership Due in " + daysLeft + " Day" + (daysLeft == 1 ? "" : "s");
                String body = daysLeft == 0
                    ? "Your AniketFitness membership expires today (" + dateLabel + "). Please renew it."
                    : "Your AniketFitness membership expires on " + dateLabel + " (" + daysLeft + " days left). Please renew it.";

                jdbc.update(
                    "INSERT INTO app_notification (id, user_id, kind, title, body, target_url) VALUES (?, ?, 'SYSTEM', ?, ?, ?)",
                    toBytes(UUID.randomUUID()),
                    cidBytes,
                    title,
                    body,
                    "/client/profile"
                );
                webPushService.sendToUser(clientId, title, body, "/client/profile");
                sent++;
            }
            if (sent > 0) {
                log.info("Sent {} morning membership due reminder(s) for {}", sent, today);
            }
        } catch (DataAccessException ex) {
            log.warn("Could not run membership reminder job: {}", ex.getMessage());
        }
        return sent;
    }

    private static UUID fromBytes(byte[] bytes) {
        ByteBuffer bb = ByteBuffer.wrap(bytes);
        return new UUID(bb.getLong(), bb.getLong());
    }

    private static byte[] toBytes(UUID uuid) {
        ByteBuffer buf = ByteBuffer.wrap(new byte[16]);
        buf.putLong(uuid.getMostSignificantBits());
        buf.putLong(uuid.getLeastSignificantBits());
        return buf.array();
    }
}
