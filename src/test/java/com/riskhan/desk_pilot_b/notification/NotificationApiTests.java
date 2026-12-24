package com.riskhan.desk_pilot_b.notification;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationApiTests extends ApiTestSupport {

    @Test
    void repliesNotifyTheOtherSideAndNotesNotifyNobody() throws Exception {
        Company company = newCompany();
        String categoryId = newCategory(company, "Repairs");
        String customer = newCustomerToken(company, "customer@test.lk");
        String agentId = newStaff(company, "agent@test.lk", "AGENT");
        String agent = loginToken(company, "agent@test.lk");
        setAvailable(agent, false);
        Map<String, String> fields = Map.of("subject", "Phone", "description", "Text", "categoryId", categoryId);
        String first = read(postForm(customer, "/tickets", fields), "$.ticket.id");
        String second = read(postForm(customer, "/tickets", fields), "$.ticket.id");

        post(agent, "/tickets/" + first + "/take", null).andExpect(status().isOk());
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(0)); // took it themselves
        put(company.adminToken(), "/tickets/" + second + "/assignee", "{\"agentId\":\"" + agentId + "\"}");
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(1));

        postForm(agent, "/tickets/" + first + "/messages", Map.of("body", "Note", "internal", "true"));
        get(customer, "/notifications").andExpect(jsonPath("$.unreadCount").value(0));
        postForm(agent, "/tickets/" + first + "/messages", Map.of("body", "Hello"));
        get(customer, "/notifications")
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items[0].type").value("REPLY"))
                .andExpect(jsonPath("$.items[0].ticketId").value(first));
        postForm(customer, "/tickets/" + first + "/messages", Map.of("body", "Hi"));
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(2));

        post(agent, "/notifications/read?ticketId=" + first, null).andExpect(status().isNoContent());
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(1));
        post(agent, "/notifications/read", null).andExpect(status().isNoContent());
        get(agent, "/notifications").andExpect(jsonPath("$.unreadCount").value(0));
        get(customer, "/notifications").andExpect(jsonPath("$.unreadCount").value(1));
    }
}
