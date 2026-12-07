package com.hemreozdes.emlak_ofisi.common.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ortak ProblemDetail fabrikasının birim testleri. Spring bağlamı açılmaz.
 */
class ProblemDetailsTest {

    @Test
    @DisplayName("S0-5: fabrika durumu, açıklamayı, code'u ve instance'ı doldurur")
    void S0_5_fabrika_butunAlanlariDoldurur() {
        ProblemDetail problem = ProblemDetails.of(CommonErrorCode.VALIDATION_FAILED, "Alan geçersiz.", "/api/x");

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Alan geçersiz.");
        assertThat(problem.getProperties()).containsEntry(ProblemDetails.CODE, "VALIDATION_FAILED");
        assertThat(problem.getInstance()).isEqualTo(URI.create("/api/x"));
    }

    @Test
    @DisplayName("S0-5: geçersiz veya boş yol instance'ı boş bırakır, hata fırlatmaz")
    void S0_5_gecersizYol_instanceBosKalir() {
        assertThat(ProblemDetails.safeUri("geçersiz yol {}")).isNull(); // boşluk ve süslü parantez geçersiz URI
        assertThat(ProblemDetails.safeUri(null)).isNull();
    }
}