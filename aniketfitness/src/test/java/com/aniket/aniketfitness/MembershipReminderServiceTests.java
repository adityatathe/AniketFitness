package com.aniket.aniketfitness;

import com.aniket.aniketfitness.Service.MembershipReminderService;
import com.aniket.aniketfitness.model.Membership;
import com.aniket.aniketfitness.model.User;
import com.aniket.aniketfitness.repository.MembershipRepository;
import com.aniket.aniketfitness.repository.UserRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class MembershipReminderServiceTests {

    @Autowired
    private MembershipReminderService reminderService;

    @Autowired
    private UserRepository users;

    @Autowired
    private MembershipRepository memberships;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void sendsRemindersForFiveDaysDownToZeroDaysRemaining() {
        User u5 = new User();
        u5.setEmail("due5@aniketfitness.local");
        u5.setFullName("Due Five");
        u5.setRole(User.Role.CLIENT);
        u5.setIsActive(true);
        u5 = users.saveAndFlush(u5);

        User u0 = new User();
        u0.setEmail("due0@aniketfitness.local");
        u0.setFullName("Due Today");
        u0.setRole(User.Role.CLIENT);
        u0.setIsActive(true);
        u0 = users.saveAndFlush(u0);

        User u6 = new User();
        u6.setEmail("due6@aniketfitness.local");
        u6.setFullName("Due Six");
        u6.setRole(User.Role.CLIENT);
        u6.setIsActive(true);
        u6 = users.saveAndFlush(u6);

        LocalDate today = LocalDate.now();

        Membership m5 = new Membership();
        m5.setClientId(u5.getId());
        m5.setPlanName("Monthly Pro");
        m5.setStatus(Membership.Status.ACTIVE);
        m5.setStartDate(today.minusDays(25));
        m5.setEndDate(today.plusDays(5));
        memberships.saveAndFlush(m5);

        Membership m0 = new Membership();
        m0.setClientId(u0.getId());
        m0.setPlanName("Monthly Pro");
        m0.setStatus(Membership.Status.ACTIVE);
        m0.setStartDate(today.minusDays(30));
        m0.setEndDate(today);
        memberships.saveAndFlush(m0);

        Membership m6 = new Membership();
        m6.setClientId(u6.getId());
        m6.setPlanName("Monthly Pro");
        m6.setStatus(Membership.Status.ACTIVE);
        m6.setStartDate(today.minusDays(24));
        m6.setEndDate(today.plusDays(6));
        memberships.saveAndFlush(m6);

        int sent = reminderService.sendRemindersForDate(today);
        assertTrue(sent >= 2);

        Integer u5Count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM app_notification WHERE user_id = UNHEX(REPLACE(?, '-', '')) AND title LIKE 'Membership Due in 5 Day%'",
            Integer.class, u5.getId().toString()
        );
        Integer u0Count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM app_notification WHERE user_id = UNHEX(REPLACE(?, '-', '')) AND title = 'Membership Expires Today'",
            Integer.class, u0.getId().toString()
        );
        Integer u6Count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM app_notification WHERE user_id = UNHEX(REPLACE(?, '-', ''))",
            Integer.class, u6.getId().toString()
        );

        assertEquals(1, u5Count);
        assertEquals(1, u0Count);
        assertEquals(0, u6Count);
    }
}
