package com.riskhan.desk_pilot_b.sample;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.tenant.repository.TenantRepository;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.util.AopTestUtils;

class SampleDataTests extends ApiTestSupport {

    @Autowired
    private SampleData sampleData;

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void everyRoleCanLogInAndTheTicketsShowEveryStatus() throws Exception {
        String code = "s" + UUID.randomUUID().toString().substring(0, 8);
        sampleData.load(code);

        String admin = login(code, "admin@demo.lk");
        String customer = login(code, "customer@demo.lk");
        login(code, "agent1@demo.lk");
        login(code, "agent2@demo.lk");
        login(code, "customer2@demo.lk");
        String leader = login(code, "leader@demo.lk");

        assertThat(statuses(leader, "OPEN"))
                .containsExactlyInAnyOrder("NEW", "OPEN", "OPEN", "IN_PROGRESS", "WAITING_ON_CUSTOMER");
        assertThat(statuses(leader, "FINISHED"))
                .containsExactlyInAnyOrder("RESOLVED", "CLOSED", "CLOSED", "CLOSED");
        get(leader, "/tickets?view=ESCALATED")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].subject").value("Internet has been down since morning"))
                .andExpect(jsonPath("$.items[0].priority").value("URGENT"));
        get(customer, "/tickets").andExpect(jsonPath("$.items.length()").value(5));
        get(admin, "/audit").andExpect(jsonPath("$.items[*].action").value(hasItem("TICKET_ESCALATED")));

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        get(leader, "/reports?from=%s&to=%s&zone=UTC".formatted(today.minusDays(30), today))
                .andExpect(status().isOk());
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

    private List<String> statuses(String token, String view) throws Exception {
        String json = get(token, "/tickets?view=" + view).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.items[*].status");
    }
}
