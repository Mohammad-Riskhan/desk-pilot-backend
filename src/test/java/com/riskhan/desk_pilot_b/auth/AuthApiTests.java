package com.riskhan.desk_pilot_b.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.riskhan.desk_pilot_b.common.security.JwtService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Runs against the configured database; every test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTests {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    private String companyA;
    private String companyB;

    @BeforeEach
    void createCompanies() throws Exception {
        companyA = randomCode();
        companyB = randomCode();
        signUp(companyA).andExpect(status().isCreated());
        signUp(companyB).andExpect(status().isCreated());
    }

    @Test
    void companySignUpCreatesAnAdmin() throws Exception {
        signUp(randomCode())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("COMPANY_ADMIN"));
    }

    @Test
    void companyCodeIsUniqueIgnoringCase() throws Exception {
        signUp(companyA.toUpperCase())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMPANY_CODE_TAKEN"));
    }

    @Test
    void registrationAlwaysCreatesACustomer() throws Exception {
        send("register", """
                {"companyCode":"%s","fullName":"Nimal","email":"n@test.lk","password":"%s","role":"COMPANY_ADMIN"}
                """.formatted(companyA, PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    void emailIsUniqueWithinACompanyOnly() throws Exception {
        register(companyA, "nimal@test.lk", PASSWORD).andExpect(status().isCreated());
        register(companyA, "NIMAL@test.lk", PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        register(companyB, "nimal@test.lk", "different456").andExpect(status().isCreated());
    }

    @Test
    void accountWorksOnlyInItsOwnCompany() throws Exception {
        register(companyA, "nimal@test.lk", PASSWORD);
        login(companyA, "nimal@test.lk", PASSWORD).andExpect(status().isOk());
        login(companyB, "nimal@test.lk", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void tokenWithAnotherCompanyIdCannotReadTheUser() throws Exception {
        JwtService.Subject userA = jwtService.parse(token(register(companyA, "nimal@test.lk", PASSWORD)));
        JwtService.Subject userB = jwtService.parse(token(register(companyB, "kamala@test.lk", PASSWORD)));
        assertThat(userA.tenantId()).isNotEqualTo(userB.tenantId());

        String mixed = jwtService.createToken(userA.userId(), userB.tenantId()).value();
        me(mixed).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongLoginDetailsGiveTheSameError() throws Exception {
        for (ResultActions result : new ResultActions[] {
                login(companyA, "admin@test.lk", "wrong-password"),
                login(companyA, "nobody@test.lk", PASSWORD),
                login("nosuchcompany", "admin@test.lk", PASSWORD)}) {
            result.andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
    }

    @Test
    void meNeedsAValidToken() throws Exception {
        String token = token(login(companyA, "admin@test.lk", PASSWORD));
        me(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@test.lk"))
                .andExpect(jsonPath("$.companyCode").value(companyA));

        me("not-a-token")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidInputListsTheFields() throws Exception {
        register(companyA, "not-an-email", "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        send("login", "{broken").andExpect(status().isBadRequest());
    }

    private ResultActions signUp(String code) throws Exception {
        return send("company-signup", """
                {"companyName":"Test Company","companyCode":"%s","fullName":"Admin","email":"admin@test.lk","password":"%s"}
                """.formatted(code, PASSWORD));
    }

    private ResultActions register(String code, String email, String password) throws Exception {
        return send("register", """
                {"companyCode":"%s","fullName":"Test Customer","email":"%s","password":"%s"}
                """.formatted(code, email, password));
    }

    private ResultActions login(String code, String email, String password) throws Exception {
        return send("login", """
                {"companyCode":"%s","email":"%s","password":"%s"}
                """.formatted(code, email, password));
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token));
    }

    private static String token(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.token");
    }

    private static String randomCode() {
        return "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 15);
    }
}
