package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.hemreozdes.emlak_ofisi.employee.CreateEmployeeRequest;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S1-4 K1, K2, K4, K5, K7, K8, K10: Giriş/çıkış uçtan uca, gerçek filtre zinciri + Spring Session JDBC.
 * Cookie'ler Set-Cookie başlıklarından okunup elle geri gönderilir (tarayıcı gibi).
 * "Kimlikli mi?" ayırıcısı: olmayan çalışan → girişliyse 404, girişsizse 401.
 * Not: Oturum satırları Spring Session'ın kendi işleminde yazılır (test geri alımına dahil değil); konteyner geçicidir.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class LoginLogoutIntegrationTest {

    // Ayırt edici değerler: K10 log testinde başka metinlerle karışmasın
    private static final String USERNAME = "kanit.kullanici";
    private static final String PASSWORD = "Gizli-Sifre-K10";
    private static final String CSRF = "test-csrf-token-1";
    private static final String MISSING_EMPLOYEE = "/api/employees/999999";

    @Autowired private MockMvc mockMvc;
    @Autowired private AccountRepository accounts;
    @Autowired private EmployeeFacade employees;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private Clock clock;
    @Autowired private AuthenticationFailureHandler failureHandler;

    @BeforeEach
    void hesapOlustur() {
        long employeeId = employees.create(new CreateEmployeeRequest("Kanıt", "Kullanıcı", "kanit@ofis.com")).id();
        accounts.saveAndFlush(Account.create(employeeId, USERNAME, passwordEncoder.encode(PASSWORD), Role.ADMIN,
                clock.instant()));
    }

    // ---- yardımcılar ----

    /** Form biçiminde giriş isteği; geçerli CSRF çifti (cookie + başlık) ve ek cookie'lerle. */
    private ResultActions login(String username, String password, Cookie... extra) throws Exception {
        Cookie[] cookies = Stream.concat(Stream.of(new Cookie("XSRF-TOKEN", CSRF)), Stream.of(extra))
                .toArray(Cookie[]::new);
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", username).param("password", password)
                .cookie(cookies).header("X-XSRF-TOKEN", CSRF));
    }

    /** Yanıttaki son "name=" Set-Cookie başlığı (aynı adla silme + yeniden yazma olabilir); yoksa null. */
    private static String lastSetCookie(MvcResult result, String name) {
        return result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(h -> h.startsWith(name + "="))
                .reduce((first, second) -> second)
                .orElse(null);
    }

    /** Set-Cookie başlığından cookie değerini çıkarır ve tarayıcı gibi geri gönderilecek Cookie üretir. */
    private static Cookie sessionCookieFrom(MvcResult result) {
        String header = lastSetCookie(result, "SESSION");
        assertThat(header).as("SESSION cookie'si yazılmalı").isNotNull();
        String value = header.substring("SESSION=".length(), header.indexOf(';'));
        return new Cookie("SESSION", value);
    }

    private void hesabiPasifYap() {
        jdbcTemplate.update("UPDATE account SET active = false WHERE username = ?", USERNAME);
        entityManager.clear(); // D-28: JPA önbelleği eski nesneyi döndürmesin
        assertThat(accounts.findByUsername(USERNAME).orElseThrow().isActive()).isFalse();
    }

    // ---- testler ----

    @Test
    @DisplayName("S1-4 K1+K2: doğru giriş → 204; SESSION cookie Secure+HttpOnly+SameSite=Lax; oturumla erişim var")
    void S1_4_dogruGiris_oturumAcilir() throws Exception {
        MvcResult result = login(USERNAME, PASSWORD).andExpect(status().isNoContent()).andReturn();

        assertThat(lastSetCookie(result, "SESSION"))
                .contains("Secure").contains("HttpOnly").contains("SameSite=Lax");
        mockMvc.perform(get(MISSING_EMPLOYEE).cookie(sessionCookieFrom(result)))
                .andExpect(status().isNotFound()); // kimlik oturumdan okundu (girişsiz olsaydı 401)
    }

    @Test
    @DisplayName("S1-4 K2: yanlış şifre → 401 ACCOUNT_INVALID_CREDENTIALS; oturum açılmaz")
    void S1_4_yanlisSifre_401() throws Exception {
        login(USERNAME, "yanlis-sifre")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INVALID_CREDENTIALS"))
                .andExpect(cookie().doesNotExist("SESSION"));
    }

    @Test
    @DisplayName("S1-4 K2: bilinmeyen kullanıcı → yanlış şifreyle birebir aynı yanıt (kod + mesaj)")
    void S1_4_bilinmeyenKullanici_ayniYanit() throws Exception {
        login("olmayan.kullanici", "yanlis-sifre")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Kullanıcı adı veya şifre hatalı."));
    }

    @Test
    @DisplayName("S1-4 K4: pasif hesap + doğru şifre → 403 ACCOUNT_DISABLED")
    void S1_4_pasifDogruSifre_403() throws Exception {
        hesabiPasifYap();
        login(USERNAME, PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    @DisplayName("S1-4 K4: pasif hesap + yanlış şifre → 401 (bizim sağlayıcımız devrede; hesap durumu sızmaz)")
    void S1_4_pasifYanlisSifre_401() throws Exception {
        hesabiPasifYap();
        login(USERNAME, "yanlis-sifre")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("S1-4 K8: CSRF token'sız giriş → 403 AUTH_CSRF_INVALID (login CSRF koruması)")
    void S1_4_csrfsizGiris_403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", USERNAME).param("password", PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    @DisplayName("S1-4 K5: girişte oturum kimliği değişir; önceden bilinen (sabitlenmiş) kimlik geçersizleşir")
    void S1_4_sessionFixation_kimlikDegisir() throws Exception {
        Cookie planted = sessionCookieFrom(login(USERNAME, PASSWORD).andReturn()); // saldırganın bildiği kimlik
        Cookie renewed = sessionCookieFrom(login(USERNAME, PASSWORD, planted)
                .andExpect(status().isNoContent()).andReturn());

        assertThat(renewed.getValue()).isNotEqualTo(planted.getValue());
        mockMvc.perform(get(MISSING_EMPLOYEE).cookie(planted)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(MISSING_EMPLOYEE).cookie(renewed)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("S1-4 K7: çıkış → 204; SESSION cookie silinir; eski oturum kimliği artık çalışmaz")
    void S1_4_cikis_oturumKapanir() throws Exception {
        Cookie session = sessionCookieFrom(login(USERNAME, PASSWORD).andReturn());

        MvcResult logout = mockMvc.perform(post("/api/auth/logout")
                        .cookie(session, new Cookie("XSRF-TOKEN", CSRF)).header("X-XSRF-TOKEN", CSRF))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(lastSetCookie(logout, "SESSION")).contains("Max-Age=0");
        mockMvc.perform(get(MISSING_EMPLOYEE).cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("S1-4: anonim API isteği oturum açmaz (kaydedilmiş istek kapalı; veritabanına satır yazılmaz)")
    void S1_4_anonimIstek_oturumAcmaz() throws Exception {
        mockMvc.perform(get(MISSING_EMPLOYEE))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().doesNotExist("SESSION"));
    }

    @Test
    @DisplayName("S1-4 K10: giriş logları kullanıcı adı ve şifre içermez (yalnızca accountId)")
    void S1_4_loglar_kisiselVeriIcermez(CapturedOutput output) throws Exception {
        login(USERNAME, PASSWORD).andExpect(status().isNoContent());
        login(USERNAME, "yanlis-sifre").andExpect(status().isUnauthorized());

        assertThat(output).contains("accountId=");               // olumlu kontrol: loglar gerçekten yakalandı
        assertThat(output).doesNotContain(USERNAME).doesNotContain(PASSWORD).doesNotContain("yanlis-sifre");
    }

    @Test
    @DisplayName("S1-4: sistem hatasında giriş → 500 INTERNAL_ERROR + errorId ('şifre yanlış' denmez)")
    void S1_4_sistemHatasi_500() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        failureHandler.onAuthenticationFailure(request, response,
                new InternalAuthenticationServiceException("veritabanı erişilemez (test)"));

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(response.getContentAsString())
                .contains("\"code\":\"INTERNAL_ERROR\"").contains("\"errorId\"");
    }
}