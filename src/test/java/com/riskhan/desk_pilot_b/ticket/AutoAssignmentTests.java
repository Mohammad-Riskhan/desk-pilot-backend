package com.riskhan.desk_pilot_b.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class AutoAssignmentTests extends ApiTestSupport {

    private Company company;
    private String categoryId;
    private String customer;

    @BeforeEach
    void createCompany() throws Exception {
        company = newCompany();
        categoryId = newCategory(company, "Repairs");
        customer = newCustomerToken(company, "customer@test.lk");
    }

    @Test
    void ticketsAreSharedFairly() throws Exception {
        newStaff(company, "a@test.lk", "AGENT");
        newStaff(company, "b@test.lk", "AGENT");
        String first = assignee(create());
        String second = assignee(create());
        assertThat(first).isNotEqualTo(second);

        // Whoever resolves a ticket has the fewest open ones and gets the next
        String token = loginToken(company, second);
        String id = read(get(token, "/tickets?view=MINE"), "$.items[0].id");
        for (String status : new String[] {"IN_PROGRESS", "RESOLVED"}) {
            put(token, "/tickets/" + id + "/status", "{\"status\":\"" + status + "\"}").andExpect(status().isOk());
        }
        assertThat(assignee(create())).isEqualTo(second);
    }

    @Test
    void newTicketIsOpenAndTheAgentIsNotified() throws Exception {
        newStaff(company, "a@test.lk", "AGENT");
        create().andExpect(jsonPath("$.ticket.status").value("OPEN"));
        get(loginToken(company, "a@test.lk"), "/notifications")
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].type").value("ASSIGNED"));
    }

    @Test
    void awayAgentsGetNothing() throws Exception {
        newStaff(company, "a@test.lk", "AGENT");
        String token = loginToken(company, "a@test.lk");
        setAvailable(token, false);
        get(token, "/auth/me").andExpect(jsonPath("$.available").value(false));
        create().andExpect(jsonPath("$.ticket.status").value("NEW")).andExpect(jsonPath("$.assigneeId").isEmpty());

        put(customer, "/users/me/availability", "{\"available\":true}").andExpect(status().isForbidden());
    }

    @Test
    void onlyAgentsOfTheCategoryAreChosen() throws Exception {
        String other = newCategory(company, "Billing");
        String id = newStaff(company, "billing@test.lk", "AGENT");
        put(company.adminToken(), "/users/" + id, """
                {"fullName":"Billing","role":"AGENT","categoryIds":["%s"]}
                """.formatted(other)).andExpect(status().isOk());
        create().andExpect(jsonPath("$.assigneeId").isEmpty());

        newStaff(company, "repairs@test.lk", "AGENT"); // handles all categories
        assertThat(assignee(create())).isEqualTo("repairs@test.lk");
    }

    @Test
    void agentsOfOtherCompaniesAreNeverChosen() throws Exception {
        newStaff(newCompany(), "a@test.lk", "AGENT");
        create().andExpect(jsonPath("$.assigneeId").isEmpty());
    }

    private ResultActions create() throws Exception {
        return postForm(customer, "/tickets",
                Map.of("subject", "Broken phone", "description", "Text", "categoryId", categoryId))
                .andExpect(status().isCreated());
    }

    /** Staff created by newStaff have their email as their name. */
    private static String assignee(ResultActions ticket) throws Exception {
        return read(ticket, "$.ticket.assigneeName");
    }
}
