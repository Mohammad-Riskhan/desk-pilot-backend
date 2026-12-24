package com.riskhan.desk_pilot_b.sla;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.sla.service.SlaChecker;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Uses MEDIUM tickets: first response within 8 hours, resolution within 48. */
class SlaApiTests extends ApiTestSupport {

    @Autowired
    private SlaChecker slaChecker;

    @Autowired
    private TicketRepository ticketRepository;

    private Company company;
    private String customer;
    private String agent;
    private String leader;
    private Ticket ticket;

    @BeforeEach
    void createAssignedTicket() throws Exception {
        company = newCompany();
        String categoryId = newCategory(company, "Repairs");
        customer = newCustomerToken(company, "customer@test.lk");
        newStaff(company, "agent@test.lk", "AGENT");
        agent = loginToken(company, "agent@test.lk");
        newStaff(company, "leader@test.lk", "TEAM_LEADER");
        leader = loginToken(company, "leader@test.lk");
        String id = read(postForm(customer, "/tickets", Map.of(
                "subject", "Broken phone", "description", "Text", "categoryId", categoryId)), "$.ticket.id");
        post(agent, "/notifications/read", null); // this also clears the Hibernate session, so load the ticket afterwards
        ticket = ticketRepository.findById(UUID.fromString(id)).orElseThrow();
    }

    @Test
    void newTicketGetsDeadlinesFromItsPriority() {
        assertThat(ticket.getFirstResponseDueAt()).isEqualTo(ticket.getCreatedAt().plus(Duration.ofHours(8)));
        assertThat(ticket.getResolutionDueAt()).isEqualTo(ticket.getCreatedAt().plus(Duration.ofHours(48)));
    }

    @Test
    void agentIsWarnedOnceAt80Percent() throws Exception {
        checkAfter(Duration.ofMinutes(383));
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(0));

        checkAfter(Duration.ofMinutes(385));
        checkAfter(Duration.ofMinutes(386));
        get(agent, "/notifications")
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].type").value("SLA_WARNING"));
    }

    @Test
    void missedDeadlineEscalatesOnce() throws Exception {
        checkAfter(Duration.ofHours(8));
        checkAfter(Duration.ofHours(9));

        get(leader, "/tickets/" + ticket.getId())
                .andExpect(jsonPath("$.ticket.priority").value("HIGH"))
                .andExpect(jsonPath("$.ticket.sla.escalated").value(true));
        get(leader, "/tickets?view=ESCALATED").andExpect(jsonPath("$.totalItems").value(1));
        for (String token : new String[] {leader, agent}) {
            get(token, "/notifications")
                    .andExpect(jsonPath("$.unreadCount").value(1))
                    .andExpect(jsonPath("$.items[0].type").value("ESCALATED"));
        }
    }

    @Test
    void customersDoNotSeeSlaOrEscalation() throws Exception {
        checkAfter(Duration.ofHours(8));

        get(customer, "/tickets/" + ticket.getId()).andExpect(jsonPath("$.ticket.sla").isEmpty());
        get(customer, "/tickets/" + ticket.getId() + "/messages").andExpect(jsonPath("$.length()").value(2));
        get(agent, "/tickets/" + ticket.getId() + "/messages")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].eventType").value("ESCALATED"))
                .andExpect(jsonPath("$[2].authorName").isEmpty());
    }

    @Test
    void firstReplyMeetsTheFirstDeadlineAndTheSecondGetsItsOwnWarning() throws Exception {
        checkAfter(Duration.ofMinutes(385));
        postForm(agent, "/tickets/" + ticket.getId() + "/messages", Map.of("body", "Hello"));

        checkAfter(Duration.ofHours(9));
        assertThat(ticket.getEscalatedAt()).isNull();
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(1));
        checkAfter(Duration.ofHours(39));
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(2));
    }

    @Test
    void internalNoteIsNotAFirstResponse() throws Exception {
        postForm(agent, "/tickets/" + ticket.getId() + "/messages", Map.of("body", "Note", "internal", "true"));
        assertThat(ticket.getFirstRespondedAt()).isNull();
    }

    @Test
    void timerPausesWhileWaitingOnTheCustomer() {
        Instant due = ticket.getResolutionDueAt();
        ticket.moveTo(TicketStatus.IN_PROGRESS);
        ticket.moveTo(TicketStatus.WAITING_ON_CUSTOMER);

        checkAfter(Duration.ofDays(10));
        assertThat(ticket.getEscalatedAt()).isNull();

        ticket.setPausedAt(ticket.getPausedAt().minus(Duration.ofHours(5)));
        ticket.moveTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getResolutionDueAt()).isEqualTo(due.plus(Duration.ofHours(5)));
        assertThat(ticket.isTimerRunning()).isTrue();
    }

    @Test
    void pauseAfterTheFirstReplyKeepsItsDeadline() {
        Instant firstDue = ticket.getFirstResponseDueAt();
        ticket.markFirstResponse();
        ticket.moveTo(TicketStatus.WAITING_ON_CUSTOMER);
        ticket.setPausedAt(ticket.getPausedAt().minus(Duration.ofHours(5)));
        ticket.moveTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getFirstResponseDueAt()).isEqualTo(firstDue);
    }

    @Test
    void waitingTimeCountsWhenTheTicketIsResolvedWhileWaiting() {
        Instant due = ticket.getResolutionDueAt();
        ticket.moveTo(TicketStatus.WAITING_ON_CUSTOMER);
        ticket.setPausedAt(ticket.getPausedAt().minus(Duration.ofHours(5)));
        ticket.moveTo(TicketStatus.RESOLVED);
        assertThat(ticket.getResolutionDueAt()).isEqualTo(due.plus(Duration.ofHours(5)));

        // Closing later is not part of the resolution time
        Instant resolvedAt = ticket.getResolvedAt();
        ticket.setPausedAt(ticket.getPausedAt().minus(Duration.ofHours(5)));
        ticket.moveTo(TicketStatus.CLOSED);
        assertThat(ticket.getResolutionDueAt()).isEqualTo(due.plus(Duration.ofHours(5)));
        assertThat(ticket.getResolvedAt()).isEqualTo(resolvedAt);
    }

    @Test
    void reopeningClearsTheResolvedTime() {
        ticket.moveTo(TicketStatus.RESOLVED);
        assertThat(ticket.getResolvedAt()).isNotNull();
        ticket.moveTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getResolvedAt()).isNull();
    }

    @Test
    void changingThePriorityMovesTheDeadlines() throws Exception {
        put(leader, "/tickets/" + ticket.getId() + "/priority", "{\"priority\":\"URGENT\"}");
        assertThat(ticket.getFirstResponseDueAt()).isEqualTo(ticket.getCreatedAt().plus(Duration.ofHours(1)));
    }

    @Test
    void adminChangesTargetsForNewTickets() throws Exception {
        get(company.adminToken(), "/sla-targets")
                .andExpect(jsonPath("$[0].priority").value("URGENT"))
                .andExpect(jsonPath("$[0].firstResponseMinutes").value(60));

        put(company.adminToken(), "/sla-targets", targets(5, 10))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstResponseMinutes").value(5));
        put(company.adminToken(), "/sla-targets", targets(10, 5))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLA_TARGETS_INVALID"));
        put(company.adminToken(), "/sla-targets", targets(0, 5)).andExpect(status().isBadRequest());
        put(company.adminToken(), "/sla-targets", "{\"targets\":[]}").andExpect(status().isConflict());
        put(leader, "/sla-targets", targets(5, 10)).andExpect(status().isForbidden());
        get(newCompany().adminToken(), "/sla-targets").andExpect(jsonPath("$[0].firstResponseMinutes").value(60));
    }

    private void checkAfter(Duration age) {
        slaChecker.check(ticket.getId(), ticket.getCreatedAt().plus(age));
    }

    private static String targets(int firstResponse, int resolution) {
        StringBuilder json = new StringBuilder();
        for (String priority : new String[] {"LOW", "MEDIUM", "HIGH", "URGENT"}) {
            json.append(json.isEmpty() ? "" : ",").append("""
                    {"priority":"%s","firstResponseMinutes":%d,"resolutionMinutes":%d}
                    """.formatted(priority, firstResponse, resolution));
        }
        return "{\"targets\":[" + json + "]}";
    }
}
