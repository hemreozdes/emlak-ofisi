package com.hemreozdes.emlak_ofisi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S0-6 kabul kriterleri: Arayüz ve API aynı adresten, güvenlik kuralları bozulmadan servis edilir.
 * Tam uygulama bağlamı + gerçek PostgreSQL. Docker açık olmalı; arayüz derlenmiş olmalı (mvnw verify bunu yapar).
 * Not: MockMvc sunucu içi yönlendirmeyi (forward) çalıştırmaz, yalnızca kaydeder; testler hedefi doğrular.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SpaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("S0-6 K1: derlenmiş arayüz uygulamanın içinde (static/index.html)")
    void S0_6_arayuz_uygulamanınIcinde() {
        assertThat(new ClassPathResource("static/index.html").exists()).isTrue();
    }

    @Test
    @DisplayName("S0-6 K2: kök adres arayüzü döner")
    void S0_6_kokAdres_arayuzuDoner() throws Exception {
        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(result.getResponse().getForwardedUrl()).endsWith("index.html"); // Spring Boot karşılama sayfası
    }

    @Test
    @DisplayName("S0-6 K3: SPA adresleri (tek ve çok parçalı) index.html'e yönlenir")
    void S0_6_spaAdresleri_indexeYonlenir() throws Exception {
        mockMvc.perform(get("/aksiyonlar"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
        mockMvc.perform(get("/musteriler/42"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    @DisplayName("S0-6 K4: SPA kuralı API'yi gölgelemez; bilinmeyen API adresi hâlâ 401")
    void S0_6_spaKurali_apiyiGolgelemez() throws Exception {
        mockMvc.perform(get("/api/olmayan"))
                .andExpect(status().isUnauthorized())
                .andExpect(forwardedUrl(null)); // index.html'e yönlenmedi
    }

    @Test
    @DisplayName("S0-6 K4: yalnızca GET gevşetildi; aynı adrese POST engellenir")
    void S0_6_yalnizcaGetGevsetildi() throws Exception {
        mockMvc.perform(post("/aksiyonlar"))
                .andExpect(status().is4xxClientError()) // kimlik yok / CSRF token yok
                .andExpect(forwardedUrl(null));
    }

    @Test
    @DisplayName("S0-6: olmayan dosya index.html'e yönlenmez, 404 döner")
    void S0_6_olmayanDosya_404Doner() throws Exception {
        mockMvc.perform(get("/assets/olmayan.js"))
                .andExpect(status().isNotFound())
                .andExpect(forwardedUrl(null));
    }

    @Test
    @DisplayName("S0-6 K5: arayüz Content-Security-Policy başlığıyla servis edilir")
    void S0_6_csp_basligiVar() throws Exception {
        MvcResult result = mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Content-Security-Policy"))
                .andReturn();
        assertThat(result.getResponse().getHeader("Content-Security-Policy")).contains("default-src 'self'");
    }
}