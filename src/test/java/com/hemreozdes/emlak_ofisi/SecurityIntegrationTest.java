package com.hemreozdes.emlak_ofisi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S0-5 kabul kriterleri: Güvenlik zinciri Spring'in GERÇEKTEN kurduğu hâliyle test edilir
 * (tam uygulama bağlamı + gerçek PostgreSQL). Docker açık olmalı.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, SecurityIntegrationTest.SecuredTestController.class})
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    /** Yalnızca testte var olan korumalı uçlar. */
    @RestController
    static class SecuredTestController {

        @GetMapping("/api/test/secured")
        String secured() {
            return "ok";
        }

        @PreAuthorize("denyAll()") // kimse erişemez: metot güvenliği açıksa 403, kapalıysa 200 döner
        @GetMapping("/api/test/deny-all")
        String denyAll() {
            return "BU METIN GORUNMEMELI";
        }
    }

    @Test
    @DisplayName("S0-5 K1: kimliksiz istek 401 ProblemDetail alır; var olmayan API adresi de 404 değil 401 döner")
    void S0_5_kimliksizIstek_401Doner() throws Exception {
        mockMvc.perform(get("/api/test/secured"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHENTICATED"));

        mockMvc.perform(get("/api/olmayan-adres")) // adres keşfi engellenir
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("S0-5 K1 (kontrol): kimliği doğrulanmış istek korumalı uca ulaşır")
    void S0_5_kimlikliIstek_korumaliUcaUlasir() throws Exception {
        // Olumlu kontrol: Zincir "her şeyi reddeden" bozuk bir zincir değil
        mockMvc.perform(get("/api/test/secured"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @Test
    @WithMockUser
    @DisplayName("S0-5 K2: metot güvenliği açık; yetkisiz kullanıcı 403 ProblemDetail alır")
    void S0_5_metotGuvenligi_acikVe403Doner() throws Exception {
        // Aynı zamanda D-13'ün uçtan uca kanıtı: GlobalExceptionHandler güvenlik istisnasını yutmadı
        mockMvc.perform(get("/api/test/deny-all"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTH_ACCESS_DENIED"));
    }

    @Test
    @DisplayName("S0-5 K3: sağlık ucu kimliksiz açık ve ayrıntı sızdırmaz")
    void S0_5_saglikUcu_acikVeAyrintisiz() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist()) // db, diskSpace listesi yok
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("S0-5 K4: diğer actuator uçları kimliksiz erişilemez")
    void S0_5_digerActuatorUclari_kapali() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("S0-5 K5: statik dosya yolları kimlik doğrulama istemez")
    void S0_5_statikYollar_401Donmez() throws Exception {
        // S0-6'dan itibaren arayüz JAR'a derleniyor: dosya var ve kimlik doğrulamasız 200 döner
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("S0-5 K6: Spring'in ürettiği varsayılan kullanıcı yok (açılışta şifre loglanmaz)")
    void S0_5_varsayilanKullaniciYok() {
        // Spring kendi deposunu kursaydı "user" adlı kullanıcı ve loglanmış şifresi olurdu.
        // S1-4'ten itibaren depo identity'nin hesap tablosu: "user" adlı hesap yok.
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("user"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    @DisplayName("S0-5 K7: güvenlik başlıkları her yanıtta var")
    void S0_5_guvenlikBasliklari_var() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff")) // tarayıcı içerik türünü tahmin etmez
                .andExpect(header().string("X-Frame-Options", "DENY"));         // sayfa başka sitede çerçeveye alınamaz
    }
}