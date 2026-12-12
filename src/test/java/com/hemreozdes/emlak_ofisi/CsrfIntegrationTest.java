package com.hemreozdes.emlak_ofisi;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S1-4 K8: CSRF SPA kalıbı uçtan uca (gerçek filtre zinciri). csrf() test yardımcısı BİLEREK kullanılmıyor:
 * gerçek cookie + başlık akışı sınanıyor. Veri yazılmaz: geçerli token testi doğrulama hatasında (400) durur.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CsrfIntegrationTest {

    private static final String TOKEN = "test-csrf-token-1";

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("S1-4 K8: ilk GET yanıtı XSRF-TOKEN cookie'si verir; JS okuyabilir (HttpOnly değil)")
    void S1_4_getYaniti_csrfCookieVerir() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    @DisplayName("S1-4 K8: token'sız POST → 403 AUTH_CSRF_INVALID (yetkili kullanıcıda bile)")
    void S1_4_tokensizPost_csrfReddi() throws Exception {
        mockMvc.perform(post("/api/employees").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    @DisplayName("S1-4 K8: cookie ile başlık eşleşmezse → 403 AUTH_CSRF_INVALID")
    void S1_4_eslesmeyenToken_csrfReddi() throws Exception {
        mockMvc.perform(post("/api/employees").with(user("admin").roles("ADMIN"))
                        .cookie(new Cookie("XSRF-TOKEN", TOKEN))
                        .header("X-XSRF-TOKEN", "baska-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_CSRF_INVALID"));
    }

    @Test
    @DisplayName("S1-4 K8: cookie ile başlık eşleşirse CSRF geçilir; istek denetleyiciye ulaşır (400 doğrulama)")
    void S1_4_eslesenToken_csrfGecer() throws Exception {
        mockMvc.perform(post("/api/employees").with(user("admin").roles("ADMIN"))
                        .cookie(new Cookie("XSRF-TOKEN", TOKEN))
                        .header("X-XSRF-TOKEN", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())                        // CSRF geçti, boş gövde doğrulamada kaldı
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}