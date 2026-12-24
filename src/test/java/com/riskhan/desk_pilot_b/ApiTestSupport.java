package com.riskhan.desk_pilot_b;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Helpers for API tests. They run against the configured database, and every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {"app.uploads.dir=target/test-uploads", "app.sla.check-interval=1d", "app.ai.api-key="})
public abstract class ApiTestSupport {

    protected static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mvc;

    public record Company(String code, String adminToken) {
    }

    protected Company newCompany() throws Exception {
        String code = "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
        ResultActions result = post(null, "/auth/company-signup", """
                {"companyName":"Test","companyCode":"%s","fullName":"Admin","email":"admin@test.lk","password":"%s"}
                """.formatted(code, PASSWORD)).andExpect(status().isCreated());
        return new Company(code, read(result, "$.token"));
    }

    protected String newCustomerToken(Company company, String email) throws Exception {
        return read(post(null, "/auth/register", """
                {"companyCode":"%s","fullName":"Customer","email":"%s","password":"%s"}
                """.formatted(company.code(), email, PASSWORD)).andExpect(status().isCreated()), "$.token");
    }

    protected String loginToken(Company company, String email) throws Exception {
        return read(post(null, "/auth/login", """
                {"companyCode":"%s","email":"%s","password":"%s"}
                """.formatted(company.code(), email, PASSWORD)).andExpect(status().isOk()), "$.token");
    }

    /** Creates a staff member and returns their id. */
    protected String newStaff(Company company, String email, String role) throws Exception {
        return read(post(company.adminToken(), "/users", """
                {"fullName":"%s","email":"%s","password":"%s","role":"%s","categoryIds":[]}
                """.formatted(email, email, PASSWORD, role)).andExpect(status().isCreated()), "$.id");
    }

    /** Agents are available by default, so new tickets would be assigned to them. */
    protected void setAvailable(String agentToken, boolean available) throws Exception {
        put(agentToken, "/users/me/availability", "{\"available\":" + available + "}")
                .andExpect(status().isNoContent());
    }

    /** Returns the id of the new category. */
    protected String newCategory(Company company, String name) throws Exception {
        return read(post(company.adminToken(), "/categories", """
                {"name":"%s","defaultPriority":"MEDIUM"}
                """.formatted(name)).andExpect(status().isCreated()), "$.id");
    }

    protected ResultActions get(String token, String path) throws Exception {
        return send(HttpMethod.GET, token, path, null);
    }

    protected ResultActions post(String token, String path, String json) throws Exception {
        return send(HttpMethod.POST, token, path, json);
    }

    protected ResultActions put(String token, String path, String json) throws Exception {
        return send(HttpMethod.PUT, token, path, json);
    }

    /** Sends a form with files, as the ticket and message forms do. */
    protected ResultActions postForm(
            String token, String path, Map<String, String> fields, MockMultipartFile... files) throws Exception {
        var request = multipart("/api/v1" + path);
        for (MockMultipartFile file : files) {
            request.file(file);
        }
        fields.forEach(request::param);
        request.header("Authorization", "Bearer " + token);
        return mvc.perform(request);
    }

    protected static String read(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
    }

    private ResultActions send(HttpMethod method, String token, String path, String json) throws Exception {
        MockHttpServletRequestBuilder request = request(method, "/api/v1" + path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }
}
