package com.riskhan.desk_pilot_b.sample;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.tenant.repository.TenantRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

class SampleDataTests extends ApiTestSupport {

    @Autowired
    private SampleData sampleData;

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void thereIsOneExampleOfEachFunction() throws Exception {
        String code = "s" + UUID.randomUUID().toString().substring(0, 8);
        sampleData.load(code);

        String admin = login(code, "admin@demo.lk");
        String leader = login(code, "leader@demo.lk");
        String agent1 = login(code, "agent1@demo.lk");
        String agent2 = login(code, "agent2@demo.lk");
        String customer = login(code, "customer@demo.lk");

        assertThat(tickets(customer, "", "subject")).hasSize(9);
        assertThat(tickets(leader, "?view=FINISHED", "status")).containsExactlyInAnyOrder("RESOLVED", "CLOSED");
        assertThat(tickets(leader, "?view=OPEN", "status")).containsExactlyInAnyOrder(
                "NEW", "OPEN", "OPEN", "OPEN", "IN_PROGRESS", "IN_PROGRESS", "WAITING_ON_CUSTOMER");
        assertThat(tickets(leader, "?view=UNASSIGNED", "subject")).containsExactly("Can I keep my router when I move?");
        assertThat(tickets(leader, "?view=ESCALATED", "subject")).containsExactly("Internet has been down all day");
        assertThat(tickets(agent2, "?view=MINE", "subject")).contains("Voicemail does not work");

        assertThat(notifications(agent1)).contains("ASSIGNED", "SLA_WARNING", "ESCALATED");
        assertThat(notifications(leader)).containsExactly("ESCALATED");
        assertThat(notifications(customer)).contains("REPLY");

        String charged = "/tickets/" + ticketId(leader, "OPEN", "charged");
        get(leader, charged + "/messages")
                .andExpect(jsonPath("$[*].type").value(hasItem("NOTE")))
                .andExpect(jsonPath("$[0].attachments[0].fileName").value("receipt.png"));
        get(leader, "/tickets/" + ticketId(leader, "OPEN", "wrong"))
                .andExpect(jsonPath("$.suggestion.priority").value("MEDIUM"));
        get(customer, "/tickets/" + ticketId(customer, "FINISHED", "slow"))
                .andExpect(jsonPath("$.rating.stars").value(2));

        List<String> actions = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            actions.addAll(values(admin, "/audit?page=" + page, "$.items[*].action"));
        }
        assertThat(actions).contains("LOGIN", "TICKET_ESCALATED", "TICKET_CATEGORY_CHANGED",
                "TICKET_PRIORITY_CHANGED", "SLA_TARGET_CHANGED", "USER_CREATED", "CATEGORY_CREATED");
    }

    @Test
    void loadsNothingWhenACompanyExists() throws Exception {
        newCompany();
        long before = tenantRepository.count();
        SampleData target = AopTestUtils.getTargetObject(sampleData);
        ReflectionTestUtils.setField(target, "enabled", true);
        try {
            sampleData.run(null);
        } finally {
            ReflectionTestUtils.setField(target, "enabled", false);
        }
        assertThat(tenantRepository.count()).isEqualTo(before);
    }

    private String login(String code, String email) throws Exception {
        return read(post(null, "/auth/login", """
                {"companyCode":"%s","email":"%s","password":"%s"}
                """.formatted(code, email, SampleData.PASSWORD)).andExpect(status().isOk()), "$.token");
    }

    private String ticketId(String token, String view, String word) throws Exception {
        return read(get(token, "/tickets?view=" + view + "&search=" + word), "$.items[0].id");
    }

    private List<String> tickets(String token, String query, String field) throws Exception {
        return values(token, "/tickets" + query, "$.items[*]." + field);
    }

    private List<String> notifications(String token) throws Exception {
        return values(token, "/notifications", "$.items[*].type");
    }

    private List<String> values(String token, String path, String jsonPath) throws Exception {
        String json = get(token, path).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, jsonPath);
    }
}
