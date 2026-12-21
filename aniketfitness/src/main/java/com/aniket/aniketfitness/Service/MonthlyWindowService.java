package com.aniket.aniketfitness.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Enforces the monthly 1st–5th check-in window for weight, measurements, and progress photos. */
@Service
public class MonthlyWindowService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public boolean isWindowOpen(LocalDate today) {
        int day = today.getDayOfMonth();
        return day >= 1 && day <= 5;
    }

    public Instant[] currentCycleBounds(LocalDate today, ZoneId zone) {
        LocalDate start = today.withDayOfMonth(1);
        LocalDate endExclusive = today.getDayOfMonth() <= 5
            ? today.withDayOfMonth(6)
            : today.plusMonths(1).withDayOfMonth(1);
        return new Instant[] {
            start.atStartOfDay(zone).toInstant(),
            endExclusive.atStartOfDay(zone).toInstant()
        };
    }

    public String nextOpenDateLabel(LocalDate today) {
        LocalDate next = today.getDayOfMonth() <= 5
            ? today
            : today.plusMonths(1).withDayOfMonth(1);
        return DATE_FMT.format(next);
    }
}
