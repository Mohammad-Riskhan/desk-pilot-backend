package com.riskhan.desk_pilot_b.ticket;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class TicketApiTests extends ApiTestSupport {

    private Company company;
    private String categoryId;
    private String customer;
    private String agentId;
    private String agent;
    private String leader;

    @BeforeEach
    void createCompanyWithOneUserPerRole() throws Exception {
        company = newCompany();
        categoryId = newCategory(company, "Repairs");
        customer = newCustomerToken(company, "customer@test.lk");
        agentId = newStaff(company, "agent@test.lk", "AGENT");
        agent = loginToken(company, "agent@test.lk");
        setAvailable(agent, false); // these tests assign tickets by hand
        newStaff(company, "leader@test.lk", "TEAM_LEADER");
        leader = loginToken(company, "leader@test.lk");
    }

    @Test
    void newTicketHasANumberAndTheCategoryPriority() throws Exception {
        String code = company.code().toUpperCase(Locale.ROOT);
        create(customer, "First")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticket.key").value(code + "-1001"))
                .andExpect(jsonPath("$.ticket.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.ticket.status").value("NEW"))
                .andExpect(jsonPath("$.ticket.priority").value("MEDIUM"));
        create(customer, "Second").andExpect(jsonPath("$.ticket.key").value(code + "-1002"));
    }

    @Test
    void staffCreateTicketsForACustomer() throws Exception {
        Map<String, String> fields = Map.of(
                "subject", "By phone", "description", "Text", "categoryId", categoryId,
                "customerEmail", "Customer@test.lk");
        String id = ticketId(postForm(agent, "/tickets", fields).andExpect(status().isCreated()));
        get(customer, "/tickets/" + id).andExpect(status().isOk());

        create(agent, "Nobody")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void fullFlowFromNewToClosed() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));

        post(agent, "/tickets/" + id + "/take", null).andExpect(jsonPath("$.ticket.status").value("OPEN"));
        reply(agent, id, "Hello", false).andExpect(status().isCreated());
        get(agent, "/tickets/" + id)
                .andExpect(jsonPath("$.ticket.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.actions.statuses", containsInAnyOrder("WAITING_ON_CUSTOMER", "RESOLVED")));
        setStatus(agent, id, "WAITING_ON_CUSTOMER").andExpect(status().isOk());
        reply(customer, id, "Here you go", false);
        get(customer, "/tickets/" + id).andExpect(jsonPath("$.ticket.status").value("IN_PROGRESS"));
        setStatus(agent, id, "RESOLVED").andExpect(status().isOk());
        setStatus(customer, id, "IN_PROGRESS").andExpect(status().isOk());
        setStatus(agent, id, "RESOLVED").andExpect(status().isOk());
        reply(customer, id, "Still broken", false);
        get(customer, "/tickets/" + id).andExpect(jsonPath("$.ticket.status").value("IN_PROGRESS"));
        setStatus(agent, id, "RESOLVED").andExpect(status().isOk());
        setStatus(customer, id, "CLOSED").andExpect(status().isOk());

        reply(customer, id, "One more", false).andExpect(status().isForbidden());
        reply(leader, id, "Note", true).andExpect(status().isForbidden());
        setStatus(customer, id, "IN_PROGRESS").andExpect(status().isConflict());
        assign(leader, id, agentId).andExpect(status().isForbidden());
    }

    @Test
    void statusRulesAreEnforced() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));
        setStatus(customer, id, "CLOSED")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STATUS_NOT_ALLOWED"));
        setStatus(leader, id, "RESOLVED").andExpect(status().isConflict());
        post(agent, "/tickets/" + id + "/take", null);
        setStatus(agent, id, "CLOSED").andExpect(status().isConflict());
    }

    @Test
    void customersNeverSeeInternalNotes() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));
        post(agent, "/tickets/" + id + "/take", null);
        String note = "/tickets/" + id + "/messages";
        String fileId = read(
                postForm(agent, note, Map.of("body", "Secret", "internal", "true"), file("cost.pdf")),
                "$.attachments[0].id");

        get(customer, note)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].body").value("Description"))
                .andExpect(jsonPath("$[1].eventType").value("ASSIGNED"));
        get(agent, note).andExpect(jsonPath("$.length()").value(3)).andExpect(jsonPath("$[2].type").value("NOTE"));
        get(customer, "/attachments/" + fileId).andExpect(status().isNotFound());
        get(agent, "/attachments/" + fileId).andExpect(status().isOk());
        reply(customer, id, "Note", true).andExpect(status().isForbidden());
    }

    @Test
    void agentsWorkOnlyOnTheirOwnTickets() throws Exception {
        newStaff(company, "other@test.lk", "AGENT");
        String other = loginToken(company, "other@test.lk");
        setAvailable(other, false);
        String id = ticketId(create(customer, "Broken phone"));

        reply(agent, id, "Hi", false).andExpect(status().isForbidden());
        setPriority(agent, id, "HIGH").andExpect(status().isForbidden());
        assign(agent, id, agentId).andExpect(status().isForbidden());

        post(agent, "/tickets/" + id + "/take", null).andExpect(status().isOk());
        setPriority(agent, id, "HIGH").andExpect(jsonPath("$.ticket.priority").value("HIGH"));
        get(other, "/tickets/" + id).andExpect(status().isNotFound());
        post(other, "/tickets/" + id + "/take", null).andExpect(status().isNotFound());
    }

    @Test
    void customersSeeOnlyTheirOwnTickets() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));
        String stranger = newCustomerToken(company, "stranger@test.lk");

        get(stranger, "/tickets").andExpect(jsonPath("$.totalItems").value(0));
        for (String path : new String[] {"/tickets/" + id, "/tickets/" + id + "/messages"}) {
            get(stranger, path).andExpect(status().isNotFound());
        }
        reply(stranger, id, "Hi", false).andExpect(status().isNotFound());
        post(customer, "/tickets/" + id + "/take", null).andExpect(status().isForbidden());
        setPriority(customer, id, "URGENT").andExpect(status().isForbidden());
    }

    @Test
    void otherCompaniesCannotReadOrChangeTickets() throws Exception {
        String id = ticketId(postForm(customer, "/tickets", form("Broken phone"), file("a.png")));
        String fileId = read(get(customer, "/tickets/" + id + "/messages"), "$[0].attachments[0].id");
        Company other = newCompany();
        String otherAgent = newStaff(other, "agent@test.lk", "AGENT");
        String otherAdmin = other.adminToken();

        get(otherAdmin, "/tickets").andExpect(jsonPath("$.totalItems").value(0));
        get(otherAdmin, "/tickets/" + id).andExpect(status().isNotFound());
        get(otherAdmin, "/tickets/" + id + "/messages").andExpect(status().isNotFound());
        get(otherAdmin, "/attachments/" + fileId).andExpect(status().isNotFound());
        reply(otherAdmin, id, "Hi", false).andExpect(status().isNotFound());
        setPriority(otherAdmin, id, "LOW").andExpect(status().isNotFound());
        assign(leader, id, otherAgent).andExpect(status().isNotFound());
        create(newCustomerToken(other, "c@test.lk"), "Wrong category").andExpect(status().isNotFound());
    }

    @Test
    void leadersAssignTicketsToAgents() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));
        get(leader, "/users/agents").andExpect(jsonPath("$.length()").value(1));
        get(agent, "/users/agents").andExpect(status().isForbidden());

        assign(leader, id, agentId)
                .andExpect(jsonPath("$.assigneeId").value(agentId))
                .andExpect(jsonPath("$.ticket.status").value("OPEN"));
        get(agent, "/tickets?view=MINE").andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void queueIsFilteredSortedAndSearched() throws Exception {
        String low = ticketId(create(customer, "Low one"));
        create(customer, "100% normal");
        String urgent = ticketId(create(customer, "Urgent one"));
        setPriority(leader, low, "LOW");
        setPriority(leader, urgent, "URGENT");

        get(agent, "/tickets?view=UNASSIGNED")
                .andExpect(jsonPath("$.items[0].subject").value("Urgent one"))
                .andExpect(jsonPath("$.items[1].subject").value("100% normal"))
                .andExpect(jsonPath("$.items[2].subject").value("Low one"));
        assign(leader, urgent, agentId);
        get(agent, "/tickets?view=MINE").andExpect(jsonPath("$.totalItems").value(1));
        get(agent, "/tickets?view=UNASSIGNED").andExpect(jsonPath("$.totalItems").value(2));
        get(leader, "/tickets?view=OPEN").andExpect(jsonPath("$.totalItems").value(3));
        get(leader, "/tickets?view=FINISHED").andExpect(jsonPath("$.totalItems").value(0));
        get(leader, "/tickets?search=ONE").andExpect(jsonPath("$.totalItems").value(2));
        get(leader, "/tickets?search=1002").andExpect(jsonPath("$.items[0].subject").value("100% normal"));
        get(leader, "/tickets?search=" + company.code() + "-1003")
                .andExpect(jsonPath("$.items[0].subject").value("Urgent one"));
    }

    @Test
    void filesAreCheckedAndDownloadedUnchanged() throws Exception {
        String id = ticketId(create(customer, "Broken phone"));
        String path = "/tickets/" + id + "/messages";
        Map<String, String> fields = Map.of("body", "See file");

        String fileId = read(
                postForm(customer, path, fields, file("..\\folder/පින්තූරය.PNG"))
                        .andExpect(jsonPath("$.attachments[0].fileName").value("පින්තූරය.PNG")),
                "$.attachments[0].id");
        get(customer, "/attachments/" + fileId)
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes("content".getBytes()))
                .andExpect(header().string("Content-Disposition", containsString("attachment")));

        postForm(customer, path, fields, file("page.html"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FILE_TYPE_NOT_ALLOWED"));
        postForm(customer, path, fields, Collections.nCopies(6, file("a.png")).toArray(MockMultipartFile[]::new))
                .andExpect(jsonPath("$.code").value("TOO_MANY_FILES"));
    }

    @Test
    void invalidTicketListsTheFields() throws Exception {
        postForm(customer, "/tickets", Map.of("subject", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(3));
        postForm(customer, "/tickets", Map.of("subject", "A", "description", "B", "categoryId", "wrong"))
                .andExpect(status().isBadRequest());
    }

    private Map<String, String> form(String subject) {
        return Map.of("subject", subject, "description", "Description", "categoryId", categoryId);
    }

    private ResultActions create(String token, String subject) throws Exception {
        return postForm(token, "/tickets", form(subject));
    }

    private ResultActions reply(String token, String id, String body, boolean internal) throws Exception {
        return postForm(token, "/tickets/" + id + "/messages",
                Map.of("body", body, "internal", String.valueOf(internal)));
    }

    private ResultActions setStatus(String token, String id, String status) throws Exception {
        return put(token, "/tickets/" + id + "/status", "{\"status\":\"" + status + "\"}");
    }

    private ResultActions setPriority(String token, String id, String priority) throws Exception {
        return put(token, "/tickets/" + id + "/priority", "{\"priority\":\"" + priority + "\"}");
    }

    private ResultActions assign(String token, String id, String agent) throws Exception {
        return put(token, "/tickets/" + id + "/assignee", "{\"agentId\":\"" + agent + "\"}");
    }

    private static String ticketId(ResultActions result) throws Exception {
        return read(result, "$.ticket.id");
    }

    private static MockMultipartFile file(String name) {
        return new MockMultipartFile("files", name, "text/html", "content".getBytes());
    }
}
