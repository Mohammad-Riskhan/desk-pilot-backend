package com.riskhan.desk_pilot_b.user;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class UserApiTests extends ApiTestSupport {

    @Test
    void adminCreatesAnAgentWhoCanLogIn() throws Exception {
        Company company = newCompany();
        String category = newCategory(company, "Repairs");

        createStaff(company, "agent@test.lk", "AGENT", quoted(category))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("AGENT"))
                .andExpect(jsonPath("$.categoryIds[0]").value(category));

        get(loginToken(company, "agent@test.lk"), "/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("AGENT"));
    }

    @Test
    void onlyAgentsKeepCategories() throws Exception {
        Company company = newCompany();
        String category = newCategory(company, "Repairs");
        String id = read(createStaff(company, "agent@test.lk", "AGENT", quoted(category)), "$.id");

        update(company, id, "TEAM_LEADER", quoted(category))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryIds.length()").value(0));
    }

    @Test
    void roleChangeWorksWithoutANewLogin() throws Exception {
        Company company = newCompany();
        String id = read(createStaff(company, "a@test.lk", "AGENT", ""), "$.id");
        String token = loginToken(company, "a@test.lk");

        update(company, id, "TEAM_LEADER", "");

        get(token, "/auth/me").andExpect(jsonPath("$.role").value("TEAM_LEADER"));
    }

    @Test
    void adminRoleCannotBeGiven() throws Exception {
        createStaff(newCompany(), "a@test.lk", "COMPANY_ADMIN", "").andExpect(status().isBadRequest());
    }

    @Test
    void adminsAndCustomersCannotBeChanged() throws Exception {
        Company company = newCompany();
        newCustomerToken(company, "c@test.lk");
        for (String group : new String[] {"STAFF", "CUSTOMERS"}) {
            String id = read(get(company.adminToken(), "/users?group=" + group), "$.items[0].id");
            update(company, id, "AGENT", "")
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("USER_NOT_EDITABLE"));
        }
    }

    @Test
    void onlyAdminsManageUsers() throws Exception {
        Company company = newCompany();
        createStaff(company, "leader@test.lk", "TEAM_LEADER", "");
        String[] tokens = {loginToken(company, "leader@test.lk"), newCustomerToken(company, "c@test.lk")};
        for (String token : tokens) {
            get(token, "/users?group=STAFF").andExpect(status().isForbidden());
            createStaff(new Company(company.code(), token), "x@test.lk", "AGENT", "")
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void companiesAreSeparate() throws Exception {
        Company company = newCompany();
        String category = newCategory(company, "Repairs");
        String id = read(createStaff(company, "a@test.lk", "AGENT", ""), "$.id");
        Company other = newCompany();

        get(other.adminToken(), "/users?group=STAFF").andExpect(jsonPath("$.totalItems").value(1));
        update(other, id, "AGENT", "").andExpect(status().isNotFound());
        createStaff(other, "b@test.lk", "AGENT", quoted(category))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void listIsSearchedAndPaginated() throws Exception {
        Company company = newCompany();
        for (int i = 0; i < 21; i++) {
            createStaff(company, "agent" + i + "@test.lk", "AGENT", "");
        }
        String admin = company.adminToken();

        get(admin, "/users?group=STAFF")
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.totalItems").value(22))
                .andExpect(jsonPath("$.totalPages").value(2));
        get(admin, "/users?group=STAFF&page=1").andExpect(jsonPath("$.items.length()").value(2));
        get(admin, "/users?group=STAFF&search=AGENT20").andExpect(jsonPath("$.totalItems").value(1));
        get(admin, "/users?group=STAFF&search=%25").andExpect(jsonPath("$.totalItems").value(0));
        get(admin, "/users?group=STAFF&page=-1").andExpect(status().isBadRequest());
        get(admin, "/users?group=WRONG").andExpect(status().isBadRequest());
    }

    private ResultActions createStaff(Company company, String email, String role, String categoryIds)
            throws Exception {
        return post(company.adminToken(), "/users", """
                {"fullName":"Staff","email":"%s","password":"%s","role":"%s","categoryIds":[%s]}
                """.formatted(email, PASSWORD, role, categoryIds));
    }

    private ResultActions update(Company company, String id, String role, String categoryIds) throws Exception {
        return put(company.adminToken(), "/users/" + id, """
                {"fullName":"Changed","role":"%s","categoryIds":[%s]}
                """.formatted(role, categoryIds));
    }

    private static String quoted(String id) {
        return '"' + id + '"';
    }
}
