package com.riskhan.desk_pilot_b.tenant;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.ai.service.AiClient;
import com.riskhan.desk_pilot_b.ai.service.AiService;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import com.riskhan.desk_pilot_b.ticket.service.TicketCreated;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class SettingsApiTests extends ApiTestSupport {

    @MockitoBean
    private AiClient aiClient;

    @Autowired
    private AiService aiService;

    @Autowired
    private TicketRepository ticketRepository;

    private Company company;
    private String customer;

    @BeforeEach
    void createCompany() throws Exception {
        company = newCompany();
        customer = newCustomerToken(company, "customer@test.lk");
    }

    @Test
    void adminChangesTheSettings() throws Exception {
        String other = newCompany().adminToken();
        get(company.adminToken(), "/settings")
                .andExpect(jsonPath("$.companyName").value("Test"))
                .andExpect(jsonPath("$.aiEnabled").value(true));
        save(" New name ", false).andExpect(status().isOk()).andExpect(jsonPath("$.companyName").value("New name"));
        get(customer, "/auth/me").andExpect(jsonPath("$.companyName").value("New name"));
        get(other, "/settings")
                .andExpect(jsonPath("$.companyName").value("Test"))
                .andExpect(jsonPath("$.aiEnabled").value(true));

        get(company.adminToken(), "/audit?action=COMPANY_RENAMED")
                .andExpect(jsonPath("$.items[0].before").value("Test"))
                .andExpect(jsonPath("$.items[0].after").value("New name"));
        get(company.adminToken(), "/audit?action=AI_SWITCHED")
                .andExpect(jsonPath("$.items[0].before").value("true"))
                .andExpect(jsonPath("$.items[0].after").value("false"));
    }

    @Test
    void onlyAdminsAndOnlyValidValues() throws Exception {
        newStaff(company, "leader@test.lk", "TEAM_LEADER");
        for (String token : new String[] {customer, loginToken(company, "leader@test.lk")}) {
            get(token, "/settings").andExpect(status().isForbidden());
            put(token, "/settings", "{\"companyName\":\"X\",\"aiEnabled\":true}").andExpect(status().isForbidden());
        }
        save(" ", true).andExpect(status().isBadRequest());
        put(company.adminToken(), "/settings", "{\"companyName\":\"X\"}").andExpect(status().isBadRequest());
    }

    @Test
    void nothingReachesTheAiWhenItIsOff() throws Exception {
        String category = newCategory(company, "Repairs");
        String id = read(postForm(customer, "/tickets", Map.of(
                "subject", "Phone", "description", "Text", "categoryId", category)), "$.ticket.id");
        String ticket = "/tickets/" + id;
        get(company.adminToken(), ticket)
                .andExpect(jsonPath("$.actions.draftReply").value(true))
                .andExpect(jsonPath("$.actions.summarize").value(true));

        save("Test", false);
        get(company.adminToken(), ticket)
                .andExpect(jsonPath("$.actions.draftReply").value(false))
                .andExpect(jsonPath("$.actions.summarize").value(false));
        post(company.adminToken(), ticket + "/ai/draft", null).andExpect(status().isForbidden());
        post(company.adminToken(), ticket + "/ai/summary", null).andExpect(status().isForbidden());
        UUID tenantId = ticketRepository.findById(UUID.fromString(id)).orElseThrow().getTenantId();
        aiService.triage(new TicketCreated(tenantId, UUID.fromString(id), "Phone", "Text"));
        verifyNoInteractions(aiClient);
    }

    private ResultActions save(String name, boolean aiEnabled) throws Exception {
        return put(company.adminToken(), "/settings",
                "{\"companyName\":\"%s\",\"aiEnabled\":%s}".formatted(name, aiEnabled));
    }
}
