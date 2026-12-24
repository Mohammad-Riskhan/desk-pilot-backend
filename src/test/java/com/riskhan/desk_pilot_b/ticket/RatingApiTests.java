package com.riskhan.desk_pilot_b.ticket;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class RatingApiTests extends ApiTestSupport {

    private Company company;
    private String customer;
    private String agent;
    private String ticket;

    @BeforeEach
    void createTicket() throws Exception {
        company = newCompany();
        String categoryId = newCategory(company, "Repairs");
        customer = newCustomerToken(company, "customer@test.lk");
        newStaff(company, "agent@test.lk", "AGENT");
        agent = loginToken(company, "agent@test.lk");
        ticket = "/tickets/" + read(postForm(customer, "/tickets", Map.of(
                "subject", "Phone", "description", "Text", "categoryId", categoryId)), "$.ticket.id");
    }

    @Test
    void ratingClosesTheTicketAndStaffSeeIt() throws Exception {
        resolve();
        get(customer, ticket).andExpect(jsonPath("$.actions.rate").value(true));
        rate(customer, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticket.status").value("CLOSED"))
                .andExpect(jsonPath("$.actions.rate").value(false));
        get(agent, ticket)
                .andExpect(jsonPath("$.rating.stars").value(4))
                .andExpect(jsonPath("$.rating.comment").value("Quick"));
        rate(customer, 1).andExpect(status().isForbidden());
    }

    @Test
    void onlyTheCustomerCanRateAndOnlyWhenResolved() throws Exception {
        rate(customer, 5).andExpect(status().isForbidden());
        resolve();
        rate(agent, 5).andExpect(status().isForbidden());
        rate(newCustomerToken(company, "other@test.lk"), 5).andExpect(status().isNotFound());
        rate(customer, 0).andExpect(status().isBadRequest());
        rate(customer, 6).andExpect(status().isBadRequest());
    }

    private void resolve() throws Exception {
        for (String status : new String[] {"IN_PROGRESS", "RESOLVED"}) {
            put(agent, ticket + "/status", "{\"status\":\"" + status + "\"}").andExpect(status().isOk());
        }
    }

    private ResultActions rate(String token, int stars) throws Exception {
        return post(token, ticket + "/rating", "{\"stars\":" + stars + ",\"comment\":\" Quick \"}");
    }
}
