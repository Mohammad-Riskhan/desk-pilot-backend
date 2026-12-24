package com.riskhan.desk_pilot_b.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.ai.dto.ReplyDraft;
import com.riskhan.desk_pilot_b.ai.dto.ThreadSummary;
import com.riskhan.desk_pilot_b.ai.dto.TriageAnswer;
import com.riskhan.desk_pilot_b.ai.service.AiClient;
import com.riskhan.desk_pilot_b.ai.service.AiService;
import com.riskhan.desk_pilot_b.common.exception.AiUnavailableException;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import com.riskhan.desk_pilot_b.ticket.service.TicketCreated;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Tests never commit, so the background triage doesn't start by itself; they call it directly. */
class AiApiTests extends ApiTestSupport {

    @MockitoBean
    private AiClient aiClient;

    @Autowired
    private AiService aiService;

    @Autowired
    private TicketRepository ticketRepository;

    private Company company;
    private String customer;
    private String agent;
    private String ticket;

    @BeforeEach
    void createTicket() throws Exception {
        company = newCompany();
        newCategory(company, "Repairs");
        String billing = newCategory(company, "Billing");
        customer = newCustomerToken(company, "customer@test.lk");
        newStaff(company, "agent@test.lk", "AGENT");
        agent = loginToken(company, "agent@test.lk");
        ticket = "/tickets/" + read(postForm(customer, "/tickets", Map.of(
                "subject", "Broken phone", "description", "It is dead!", "categoryId", billing)), "$.ticket.id");
    }

    @Test
    void acceptingASuggestionChangesTheTicket() throws Exception {
        triage(new TriageAnswer("repairs", Priority.URGENT, true));

        get(agent, ticket)
                .andExpect(jsonPath("$.suggestion.categoryName").value("Repairs"))
                .andExpect(jsonPath("$.suggestion.priority").value("URGENT"))
                .andExpect(jsonPath("$.ticket.categoryName").value("Billing"))
                .andExpect(jsonPath("$.ticket.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.ticket.unhappy").value(true));
        // The customer sees neither the suggestion nor the flag
        get(customer, ticket)
                .andExpect(jsonPath("$.suggestion").isEmpty())
                .andExpect(jsonPath("$.ticket.unhappy").value(false));
        post(customer, ticket + "/suggestion", "{\"accept\":true}").andExpect(status().isForbidden());

        post(agent, ticket + "/suggestion", "{\"accept\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket.categoryName").value("Repairs"))
                .andExpect(jsonPath("$.ticket.priority").value("URGENT"))
                .andExpect(jsonPath("$.suggestion").isEmpty());
        get(company.adminToken(), "/audit?action=TICKET_CATEGORY_CHANGED")
                .andExpect(jsonPath("$.items[0].before").value("Billing"))
                .andExpect(jsonPath("$.items[0].after").value("Repairs"));
    }

    @Test
    void ignoringASuggestionChangesNothing() throws Exception {
        triage(new TriageAnswer("Repairs", Priority.HIGH, false));
        post(agent, ticket + "/suggestion", "{\"accept\":false}")
                .andExpect(jsonPath("$.ticket.categoryName").value("Billing"))
                .andExpect(jsonPath("$.ticket.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.suggestion").isEmpty());
        post(agent, ticket + "/suggestion", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void onlyDifferencesAreSuggested() throws Exception {
        triage(new TriageAnswer("Billing", Priority.MEDIUM, false));
        get(agent, ticket).andExpect(jsonPath("$.suggestion").isEmpty());
        // A category that doesn't exist is dropped
        triage(new TriageAnswer("Spaceships", Priority.LOW, false));
        get(agent, ticket)
                .andExpect(jsonPath("$.suggestion.categoryName").isEmpty())
                .andExpect(jsonPath("$.suggestion.priority").value("LOW"));
    }

    @Test
    void unhappyTicketsAreInTheReport() throws Exception {
        triage(new TriageAnswer("Billing", Priority.MEDIUM, true));
        ticketRepository.flush();
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        get(company.adminToken(), "/reports?zone=UTC&from=" + today + "&to=" + today)
                .andExpect(jsonPath("$.satisfactionByCategory[0].name").value("Billing"))
                .andExpect(jsonPath("$.satisfactionByCategory[0].unhappyTickets").value(1))
                .andExpect(jsonPath("$.satisfactionByCategory[0].ratings").value(0))
                .andExpect(jsonPath("$.satisfactionByCategory[0].avgRating").isEmpty())
                .andExpect(jsonPath("$.satisfactionByAgent[0].unhappyTickets").value(1));
    }

    @Test
    void draftsLeaveOutInternalNotesAndAreNotSent() throws Exception {
        postForm(agent, ticket + "/messages", Map.of("body", "SECRET NOTE", "internal", "true"));
        when(aiClient.ask(any(), any(), eq(ReplyDraft.class))).thenReturn(new ReplyDraft("Hello"));
        post(agent, ticket + "/ai/draft", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Hello"));

        ArgumentCaptor<String> input = ArgumentCaptor.forClass(String.class);
        verify(aiClient).ask(any(), input.capture(), eq(ReplyDraft.class));
        assertThat(input.getValue()).contains("It is dead!").doesNotContain("SECRET NOTE", "customer@test.lk");
        // Description, assignment and note, but no reply
        get(agent, ticket + "/messages").andExpect(jsonPath("$.length()").value(3));
        post(customer, ticket + "/ai/draft", null).andExpect(status().isForbidden());
    }

    @Test
    void summariesAreForStaffOfTheCompany() throws Exception {
        postForm(agent, ticket + "/messages", Map.of("body", "Checked the battery", "internal", "true"));
        when(aiClient.ask(any(), contains("Checked the battery"), eq(ThreadSummary.class)))
                .thenReturn(new ThreadSummary("Dead phone", "Checked it", "Replace it"));
        post(agent, ticket + "/ai/summary", null).andExpect(jsonPath("$.nextStep").value("Replace it"));
        post(customer, ticket + "/ai/summary", null).andExpect(status().isForbidden());
        post(newCompany().adminToken(), ticket + "/ai/summary", null).andExpect(status().isNotFound());
    }

    @Test
    void aFailedCallIsReported() throws Exception {
        when(aiClient.ask(any(), any(), any())).thenThrow(new AiUnavailableException());
        post(agent, ticket + "/ai/draft", null)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
    }

    private void triage(TriageAnswer answer) throws Exception {
        when(aiClient.ask(any(), any(), eq(TriageAnswer.class))).thenReturn(answer);
        UUID id = UUID.fromString(ticket.substring("/tickets/".length()));
        UUID tenantId = ticketRepository.findById(id).orElseThrow().getTenantId();
        aiService.triage(new TicketCreated(tenantId, id, "Broken phone", "It is dead!"));
    }
}
