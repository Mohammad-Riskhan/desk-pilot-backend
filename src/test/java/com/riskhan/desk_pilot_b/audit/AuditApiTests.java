package com.riskhan.desk_pilot_b.audit;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class AuditApiTests extends ApiTestSupport {

    private Company company;
    private String admin;

    @BeforeEach
    void createCompany() throws Exception {
        company = newCompany();
        admin = company.adminToken();
    }

    @Test
    void ticketChangesAreRecordedWithBeforeAndAfter() throws Exception {
        String categoryId = newCategory(company, "Repairs");
        String customer = newCustomerToken(company, "customer@test.lk");
        newStaff(company, "agent@test.lk", "AGENT");
        String agent = loginToken(company, "agent@test.lk");
        String id = read(postForm(customer, "/tickets", Map.of(
                "subject", "Phone", "description", "Text", "categoryId", categoryId)), "$.ticket.id");
        put(agent, "/tickets/" + id + "/priority", "{\"priority\":\"HIGH\"}").andExpect(status().isOk());
        postForm(agent, "/tickets/" + id + "/messages", Map.of("body", "Hello")).andExpect(status().isCreated());

        find("action=TICKET_ASSIGNED")
                .andExpect(jsonPath("$.items[0].actorName").isEmpty())
                .andExpect(jsonPath("$.items[0].before").isEmpty())
                .andExpect(jsonPath("$.items[0].after").value("agent@test.lk"));
        find("action=TICKET_PRIORITY_CHANGED")
                .andExpect(jsonPath("$.items[0].actorName").value("agent@test.lk"))
                .andExpect(jsonPath("$.items[0].subject").value(company.code().toUpperCase() + "-1001"))
                .andExpect(jsonPath("$.items[0].before").value("MEDIUM"))
                .andExpect(jsonPath("$.items[0].after").value("HIGH"));
        find("action=TICKET_STATUS_CHANGED")
                .andExpect(jsonPath("$.items[0].before").value("OPEN"))
                .andExpect(jsonPath("$.items[0].after").value("IN_PROGRESS"));
        find("search=-1001").andExpect(jsonPath("$.totalItems").value(3));
        find("action=LOGIN&search=AGENT@").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void userAndSettingChangesAreRecorded() throws Exception {
        String categoryId = newCategory(company, "Repairs");
        String id = newStaff(company, "Kamal@test.lk", "AGENT");
        String update = """
                {"fullName":"Kamal","role":"%s","categoryIds":["%s"]}
                """;
        put(admin, "/users/" + id, update.formatted("AGENT", categoryId)).andExpect(status().isOk());
        put(admin, "/users/" + id, update.formatted("AGENT", categoryId)).andExpect(status().isOk()); // no change
        put(admin, "/users/" + id, update.formatted("TEAM_LEADER", categoryId)).andExpect(status().isOk());
        find("action=USER_RENAMED").andExpect(jsonPath("$.totalItems").value(1));
        find("action=USER_ROLE_CHANGED")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].before").value("AGENT"))
                .andExpect(jsonPath("$.items[0].after").value("TEAM_LEADER"));
        find("action=USER_CATEGORIES_CHANGED")
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[1].after").value("Repairs"));

        put(admin, "/categories/" + categoryId, "{\"name\":\"Fixes\",\"defaultPriority\":\"MEDIUM\"}");
        find("action=CATEGORY_RENAMED").andExpect(jsonPath("$.items[0].before").value("Repairs"));
        find("action=CATEGORY_PRIORITY_CHANGED").andExpect(jsonPath("$.totalItems").value(0));

        put(admin, "/sla-targets", """
                {"targets":[
                  {"priority":"URGENT","firstResponseMinutes":30,"resolutionMinutes":240},
                  {"priority":"HIGH","firstResponseMinutes":240,"resolutionMinutes":1440},
                  {"priority":"MEDIUM","firstResponseMinutes":480,"resolutionMinutes":2880},
                  {"priority":"LOW","firstResponseMinutes":1440,"resolutionMinutes":4320}]}
                """).andExpect(status().isOk());
        find("action=SLA_TARGET_CHANGED")
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].before").value("60 / 240"))
                .andExpect(jsonPath("$.items[0].after").value("30 / 240"));
    }

    @Test
    void onlyLeadersAndAdminsReadTheirOwnCompanysLog() throws Exception {
        newStaff(company, "agent@test.lk", "AGENT");
        newStaff(company, "leader@test.lk", "TEAM_LEADER");
        get(loginToken(company, "leader@test.lk"), "/audit").andExpect(status().isOk());
        get(loginToken(company, "agent@test.lk"), "/audit").andExpect(status().isForbidden());
        get(newCustomerToken(company, "customer@test.lk"), "/audit").andExpect(status().isForbidden());
        // A new company's log holds only its own sign-up
        get(newCompany().adminToken(), "/audit").andExpect(jsonPath("$.totalItems").value(1));
        find("action=NONSENSE").andExpect(status().isBadRequest());
    }

    private ResultActions find(String query) throws Exception {
        return get(admin, "/audit?" + query);
    }
}
