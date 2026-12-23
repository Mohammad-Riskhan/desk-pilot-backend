package com.riskhan.desk_pilot_b.category;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import org.junit.jupiter.api.Test;

class CategoryApiTests extends ApiTestSupport {

    private static final String BILLING_HIGH = """
            {"name":"Billing","defaultPriority":"HIGH"}
            """;

    @Test
    void adminCreatesAndChangesCategories() throws Exception {
        Company company = newCompany();
        newCategory(company, "Repairs");
        String id = newCategory(company, "billing");

        put(company.adminToken(), "/categories/" + id, BILLING_HIGH).andExpect(status().isOk());

        get(company.adminToken(), "/categories")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Billing"))
                .andExpect(jsonPath("$[0].defaultPriority").value("HIGH"));
    }

    @Test
    void nameIsUniqueWithinACompanyIgnoringCase() throws Exception {
        Company company = newCompany();
        newCategory(company, "BILLING");
        String repairs = newCategory(company, "Repairs");

        post(company.adminToken(), "/categories", BILLING_HIGH)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));
        put(company.adminToken(), "/categories/" + repairs, BILLING_HIGH).andExpect(status().isConflict());
        post(newCompany().adminToken(), "/categories", BILLING_HIGH).andExpect(status().isCreated());
    }

    @Test
    void customersCanReadButNotChange() throws Exception {
        Company company = newCompany();
        String id = newCategory(company, "Repairs");
        String customer = newCustomerToken(company, "c@test.lk");

        get(customer, "/categories").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        post(customer, "/categories", BILLING_HIGH)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        put(customer, "/categories/" + id, BILLING_HIGH).andExpect(status().isForbidden());
    }

    @Test
    void otherCompaniesCannotSeeOrChangeThem() throws Exception {
        String id = newCategory(newCompany(), "Repairs");
        Company other = newCompany();

        get(other.adminToken(), "/categories").andExpect(jsonPath("$.length()").value(0));
        put(other.adminToken(), "/categories/" + id, BILLING_HIGH).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        Company company = newCompany();
        post(company.adminToken(), "/categories", "{\"name\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        post(company.adminToken(), "/categories", "{\"name\":\"A\",\"defaultPriority\":\"WRONG\"}")
                .andExpect(status().isBadRequest());
    }
}
