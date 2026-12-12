package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.hemreozdes.emlak_ofisi.employee.CreateEmployeeRequest;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

import static com.hemreozdes.emlak_ofisi.CsrfTestSupport.realCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S1-4 /me: giriş yapmış kullanıcının güncel bilgisi, gerçek giriş akışı + oturum cookie'si ile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class MeEndpointIntegrationTest {

    private static final String USERNAME = "me.kullanici";
    private static final String PASSWORD = "Gizli-Sifre-Me1";

    @Autowired private MockMvc mockMvc;
    @Autowired private AccountRepository accounts;
    @Autowired private EmployeeFacade employees;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private Clock clock;

    private long accountId;
    private long employeeId;

    @BeforeEach
    void hesapOlustur() {
        employeeId = employees.create(new CreateEmployeeRequest("Ayşe", "Çelik", "ayse@ofis.com")).id();
        accountId = accounts.saveAndFlush(Account.create(employeeId, USERNAME, passwordEncoder.encode(PASSWORD),
                Role.EMPLOYEE, clock.instant())).getId();
    }

    /** Gerçek giriş; dönen SESSION cookie'sini tarayıcı gibi geri göndermek için çıkarır. */
    private Cookie loginAndGetSession() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").with(realCsrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", USERNAME).param("password", PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn();
        String header = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(h -> h.startsWith("SESSION=")).reduce((a, b) -> b).orElseThrow();
        return new Cookie("SESSION", header.substring("SESSION=".length(), header.indexOf(';')));
    }

    @Test
    @DisplayName("S1-4 /me: giriş sonrası güncel kullanıcı bilgisi; şifre özeti ve yetki listesi yanıtta yok")
    void S1_4_me_girisliKullanici() throws Exception {
        mockMvc.perform(get("/api/auth/me").cookie(loginAndGetSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(accountId))
                .andExpect(jsonPath("$.employeeId").value(employeeId))
                .andExpect(jsonPath("$.username").value(USERNAME))
                .andExpect(jsonPath("$.firstName").value("Ayşe"))
                .andExpect(jsonPath("$.lastName").value("Çelik"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))      // rol hesaptan; FACTOR_PASSWORD sızmaz (D-27)
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.authorities").doesNotExist());
    }

    @Test
    @DisplayName("S1-4 /me: girişsiz istek → 401 AUTH_UNAUTHENTICATED")
    void S1_4_me_girissiz_401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("S1-4 /me: girişten SONRA pasife çekilen hesap → 403 ACCOUNT_DISABLED (karar A)")
    void S1_4_me_sonradanPasif_403() throws Exception {
        Cookie session = loginAndGetSession();
        jdbcTemplate.update("UPDATE account SET active = false WHERE id = ?", accountId);
        entityManager.clear(); // D-28: JPA önbelleği eski nesneyi döndürmesin

        mockMvc.perform(get("/api/auth/me").cookie(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    @DisplayName("S1-4 K10: CurrentUserDto.toString kullanıcı adı ve ad/soyad içermez")
    void S1_4_dtoToString_maskeli() {
        String text = new CurrentUserDto(1L, 2L, USERNAME, "Ayşe", "Çelik", "EMPLOYEE").toString();

        assertThat(text).doesNotContain(USERNAME).doesNotContain("Ayşe").doesNotContain("Çelik");
    }
}