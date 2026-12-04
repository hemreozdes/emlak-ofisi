package com.hemreozdes.emlak_ofisi.common.error;

import org.springframework.context.annotation.Import;
import jakarta.servlet.ServletException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * S0-3 kabul kriterlerinin testleri. Yalnızca web katmanı açılır (@WebMvcTest).
 * Güvenlik filtreleri kapalı (addFilters = false): S0-5 yapılmadan her istek 401 dönerdi
 * ve testler yanlış sebeple kırılırdı. Güvenlikle birlikte davranış S0-5'te test edilir.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.ErrorTestController.class)
@Import(GlobalExceptionHandlerTest.ErrorTestController.class) // nested sınıflar taramadan hariç tutulur; açıkça yüklüyoruz
@AutoConfigureMockMvc(addFilters = false)
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    // ------------------------------------------------ yalnızca testte var olan deneme uçları

    /** Bir modülün kendi hata kodunu nasıl tanımlayacağının örneği (ör. CustomerErrorCode). */
    enum TestErrorCode implements ErrorCode {
        SAMPLE_CONFLICT(HttpStatus.CONFLICT);

        private final HttpStatus status;

        TestErrorCode(HttpStatus status) {
            this.status = status;
        }

        @Override
        public String code() {
            return name();
        }

        @Override
        public HttpStatus status() {
            return status;
        }
    }

    record SampleRequest(@NotBlank String name) {
    }

    @RestController
    static class ErrorTestController {

        @GetMapping("/test/domain")
        void domain() {
            throw new DomainException(TestErrorCode.SAMPLE_CONFLICT, "Örnek çakışma.");
        }

        @PostMapping("/test/validation")
        void validation(@Valid @RequestBody SampleRequest request) {
            // gövde geçerliyse hiçbir şey yapmaz; testler yalnızca geçersiz durumu dener
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("GIZLI_DB_BILGISI"); // istemciye sızmaması gereken iç ayrıntı
        }

        @GetMapping("/test/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("yetki yok");
        }
    }

    // ------------------------------------------------ kabul kriterleri

    @Test
    @DisplayName("S0-3 K1+K6: DomainException kodun durumunu ve code alanını döner")
    void S0_3_domainException_kodunDurumunuVeCodeAlaniniDoner() throws Exception {
        mockMvc.perform(get("/test/domain"))
                .andExpect(status().isConflict())                                       // durum koddan geldi
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))  // K6
                .andExpect(jsonPath("$.code").value("SAMPLE_CONFLICT"))                // düz alan (Jackson 3 doğrulaması)
                .andExpect(jsonPath("$.detail").value("Örnek çakışma."))
                .andExpect(jsonPath("$.instance").value("/test/domain"));
    }

    @Test
    @DisplayName("S0-3 K2+K6: doğrulama hatası 400 ve alan listesi döner")
    void S0_3_dogrulamaHatasi_400VeAlanListesiDoner() throws Exception {
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                // Mesaj metni yerel ayara göre değişir (tr/en); metni değil varlığını kontrol ediyoruz
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty());
    }

    @Test
    @DisplayName("S0-3 K3+K6: bozuk JSON 400 döner ve ayrıştırıcının iç mesajını sızdırmaz")
    void S0_3_bozukJson_icMesajSizdirmaz() throws Exception {
        MvcResult result = mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bozuk"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body)
                .doesNotContain("Unexpected character")   // Jackson'ın iç mesajı
                .doesNotContain("jackson");               // kütüphane/paket adı
    }

    @Test
    @DisplayName("S0-3 K4+K6: beklenmeyen hata iç ayrıntı sızdırmaz, errorId ile loglanır")
    void S0_3_beklenmeyenHata_icAyrintiSizdirmazVeLoglanir(CapturedOutput output) throws Exception {
        MvcResult result = mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.errorId").isNotEmpty())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body)
                .doesNotContain("GIZLI_DB_BILGISI")          // iç mesaj istemciye gitmedi
                .doesNotContain("IllegalStateException")     // sınıf adı gitmedi
                .doesNotContain("at com.hemreozdes");        // stack trace gitmedi

        String errorId = com.jayway.jsonpath.JsonPath.read(body, "$.errorId");
        assertThat(output)
                .contains(errorId)                // aynı kimlik logda: destek talebi loga bağlanabilir
                .contains("GIZLI_DB_BILGISI");    // ayrıntı yalnızca sunucu tarafında
    }

    @Test
    @DisplayName("S0-3 K5+K6: bilinmeyen adres 404 ve türetilmiş code döner")
    void S0_3_bilinmeyenAdres_404VeCodeDoner() throws Exception {
        mockMvc.perform(get("/olmayan-adres"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("HTTP_404"))
                .andExpect(jsonPath("$.instance").value("/olmayan-adres"));
    }

    @Test
    @DisplayName("S0-3 K7: güvenlik istisnası hata modeline yutulmaz, Spring Security'ye bırakılır")
    void S0_3_guvenlikIstisnasi_yutulmazGeriFirlatilir() {
        // Filtreler kapalı olduğu için istisna MockMvc'ye kadar çıkar; 500'e çevrilmediğinin kanıtı budur
        assertThatThrownBy(() -> mockMvc.perform(get("/test/access-denied")))
                .isInstanceOf(ServletException.class)
                .hasRootCauseInstanceOf(AccessDeniedException.class);
    }
}