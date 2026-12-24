package com.riskhan.desk_pilot_b.report;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.rating.service.RatingService;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** Moves tickets to March 2026, so that the numbers don't depend on the current time. */
class ReportApiTests extends ApiTestSupport {

    private static final Instant MARCH_2 = Instant.parse("2026-03-02T10:00:00Z");
    private static final String MARCH = "/reports?from=2026-03-01&to=2026-03-31&zone=UTC";

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private RatingService ratingService;

    private Company company;
    private String repairs;
    private String billing;
    private String customer;
    private String kamalId;

    @BeforeEach
    void createTickets() throws Exception {
        company = newCompany();
        repairs = newCategory(company, "Repairs");
        billing = newCategory(company, "Billing");
        customer = newCustomerToken(company, "customer@test.lk");
        kamalId = newStaff(company, "kamal@test.lk", "AGENT");
        newStaff(company, "ravi@test.lk", "AGENT");

        // Auto-assignment gives them to Kamal, Ravi and Kamal
        Ticket first = create(repairs);
        Ticket second = create(billing);
        Ticket third = create(repairs);
        // Answered after 1 h, resolved after 10 h of which 4 h waiting: within the targets
        resolved(first, 1, 10, 4, 5);
        // Answered after 9 h, but the target is 8 h
        resolved(second, 9, 20, 0, 1);
        // Still open
        third.setCreatedAt(MARCH_2.plus(Duration.ofDays(1)));
        ticketRepository.flush();
    }

    @Test
    void summaryAndDailyNumbers() throws Exception {
        admin(MARCH)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.created").value(3))
                .andExpect(jsonPath("$.summary.resolved").value(2))
                .andExpect(jsonPath("$.summary.avgFirstResponseMinutes").value(closeTo(300, 0.1)))
                .andExpect(jsonPath("$.summary.avgResolutionMinutes").value(closeTo(13 * 60, 0.1)))
                .andExpect(jsonPath("$.summary.slaMetPercent").value(50.0))
                .andExpect(jsonPath("$.daily.length()").value(31))
                .andExpect(jsonPath("$.daily[1].created").value(2))
                .andExpect(jsonPath("$.daily[1].resolved").value(1))
                .andExpect(jsonPath("$.daily[2].created").value(1))
                .andExpect(jsonPath("$.daily[2].resolved").value(1))
                .andExpect(jsonPath("$.backlogByStatus[1].status").value("OPEN"))
                .andExpect(jsonPath("$.backlogByStatus[1].count").value(1))
                .andExpect(jsonPath("$.backlogByPriority[2].priority").value("MEDIUM"))
                .andExpect(jsonPath("$.backlogByPriority[2].count").value(1));
    }

    @Test
    void daysFollowTheTimeZone() throws Exception {
        // 10:00 UTC on 2 March is 00:00 on 3 March in Kiritimati (UTC+14)
        admin("/reports?from=2026-03-02&to=2026-03-03&zone=Pacific/Kiritimati")
                .andExpect(jsonPath("$.daily[0].created").value(0))
                .andExpect(jsonPath("$.daily[1].created").value(2));
    }

    @Test
    void agentsAndUnhappyAreas() throws Exception {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        admin(MARCH)
                .andExpect(jsonPath("$.agents.length()").value(2))
                .andExpect(jsonPath("$.agents[0].name").value("kamal@test.lk"))
                .andExpect(jsonPath("$.agents[0].avgHandlingMinutes").value(closeTo(360, 0.1)))
                .andExpect(jsonPath("$.agents[0].slaBreaches").value(0))
                .andExpect(jsonPath("$.agents[1].slaBreaches").value(1))
                .andExpect(jsonPath("$.summary.avgRating").isEmpty()); // rated today, not in March
        admin("/reports?zone=UTC&from=" + today + "&to=" + today)
                .andExpect(jsonPath("$.summary.avgRating").value(3.0))
                .andExpect(jsonPath("$.satisfactionByCategory[0].name").value("Billing"))
                .andExpect(jsonPath("$.satisfactionByCategory[0].lowRatings").value(1))
                .andExpect(jsonPath("$.satisfactionByCategory[1].lowRatings").value(0))
                .andExpect(jsonPath("$.satisfactionByAgent[0].name").value("ravi@test.lk"))
                .andExpect(jsonPath("$.agents[0].resolved").value(0));
    }

    @Test
    void filtersAndRoles() throws Exception {
        admin(MARCH + "&categoryId=" + billing).andExpect(jsonPath("$.summary.created").value(1));
        admin(MARCH + "&agentId=" + kamalId).andExpect(jsonPath("$.summary.created").value(2));
        // Agents get their own numbers, even if they ask for someone else's
        get(loginToken(company, "ravi@test.lk"), MARCH + "&agentId=" + kamalId)
                .andExpect(jsonPath("$.summary.created").value(1))
                .andExpect(jsonPath("$.agents.length()").value(1))
                .andExpect(jsonPath("$.agents[0].name").value("ravi@test.lk"));
        get(customer, MARCH).andExpect(status().isForbidden());
        get(newCompany().adminToken(), MARCH)
                .andExpect(jsonPath("$.summary.created").value(0))
                .andExpect(jsonPath("$.summary.slaMetPercent").isEmpty());
    }

    @Test
    void wrongPeriodsAreRejected() throws Exception {
        admin("/reports?from=2026-03-02&to=2026-03-01&zone=UTC").andExpect(status().isConflict());
        admin("/reports?from=2025-03-01&to=2026-03-31&zone=UTC").andExpect(status().isConflict());
        admin("/reports?from=2026-03-01&to=2026-03-31&zone=Mars").andExpect(status().isBadRequest());
        admin("/reports?zone=UTC").andExpect(status().isBadRequest());
    }

    private ResultActions admin(String path) throws Exception {
        return get(company.adminToken(), path);
    }

    private Ticket create(String categoryId) throws Exception {
        String id = read(postForm(customer, "/tickets", Map.of(
                "subject", "Phone", "description", "Text", "categoryId", categoryId)), "$.ticket.id");
        return ticketRepository.findById(UUID.fromString(id)).orElseThrow();
    }

    private void resolved(Ticket ticket, int respondedAfter, int resolvedAfter, int waited, int stars) {
        ticket.setCreatedAt(MARCH_2);
        ticket.setPausedSeconds(Duration.ofHours(waited).toSeconds());
        ticket.setDeadlines(Duration.ofHours(8), Duration.ofHours(48));
        ticket.setFirstRespondedAt(MARCH_2.plus(Duration.ofHours(respondedAfter)));
        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setResolvedAt(MARCH_2.plus(Duration.ofHours(resolvedAfter)));
        ratingService.add(ticket, new RatingDto(stars, null));
    }
}
