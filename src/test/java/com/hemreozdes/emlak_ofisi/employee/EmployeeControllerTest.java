package com.hemreozdes.emlak_ofisi.employee;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static com.hemreozdes.emlak_ofisi.CsrfTestSupport.realCsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S1-2 kabul kriterleri: HTTP ucu gerçek güvenlik zinciri ve gerçek PostgreSQL ile test edilir.
 * @Transactional: her test sonunda geri alınır. POST'larda realCsrf(): gerçek SPA akışı (cookie + başlık); Spring'in csrf() yardımcısı kullanılmaz (D-29).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class EmployeeControllerTest {

    private static final String VALID_BODY = """
            {"firstName":"Ali","lastName":"Yılmaz","email":"Ali@Ofis.COM"}""";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("S1-2 K1+K2: ADMIN çalışan oluşturur → 201, Location ve normalize edilmiş e-posta")
    void S1_2_admin_olusturur_201() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ali@ofis.com"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        assertThat(result.getResponse().getHeader("Location")).endsWith("/api/employees/" + id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("S1-2 K3: aynı e-posta (farklı harf büyüklüğüyle) → 409 EMPLOYEE_EMAIL_ALREADY_EXISTS")
    void S1_2_ayniEposta_409() throws Exception {
        mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Veli","lastName":"Kaya","email":"ali@OFIS.com"}"""))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMPLOYEE_EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("ali@")))); // e-posta yanıta da yazılmaz
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("S1-2 K4: boş ad ve geçersiz e-posta → 400 VALIDATION_FAILED + alan listesi")
    void S1_2_gecersizIstek_400() throws Exception {
        mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"Yılmaz","email":"e-posta-degil"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(
                        org.hamcrest.Matchers.containsInAnyOrder("firstName", "email")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("S1-2 K5: var olan çalışan → 200")
    void S1_2_getVarOlan_200() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andReturn();
        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/employees/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ali"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("S1-2 K5: olmayan çalışan → 404 EMPLOYEE_NOT_FOUND")
    void S1_2_getOlmayan_404() throws Exception {
        mockMvc.perform(get("/api/employees/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EMPLOYEE_NOT_FOUND"));
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    @DisplayName("S1-2 K6: EMPLOYEE rolü hem oluşturamaz hem okuyamaz → 403")
    void S1_2_employeeRolu_403() throws Exception {
        mockMvc.perform(post("/api/employees").with(realCsrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_ACCESS_DENIED"));
        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("S1-2 K6: kimliksiz istek → 401")
    void S1_2_kimliksiz_401() throws Exception {
        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Location"));
    }
}