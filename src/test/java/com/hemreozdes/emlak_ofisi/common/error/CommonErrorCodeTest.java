package com.hemreozdes.emlak_ofisi.common.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hata kodu sözleşmesinin birim testleri. Spring bağlamı açılmaz; milisaniyeler içinde çalışır.
 */
class CommonErrorCodeTest {

    @Test
    @DisplayName("S0-3: her kod enum adıyla aynıdır ve BÜYÜK_HARF_SNAKE_CASE biçimindedir")
    void S0_3_kodBicimi_enumAdiylaAyniVeAsciiBuyukHarf() {
        for (CommonErrorCode errorCode : CommonErrorCode.values()) {
            assertThat(errorCode.code())
                    .isEqualTo(errorCode.name())
                    // Yalnızca ASCII: Türkçe yerel ayarın (D-03) "I/ı" dönüşümü kodu asla bozamaz
                    .matches("[A-Z][A-Z0-9_]*");
        }
    }

    @Test
    @DisplayName("S0-3: teknik kodlar doğru HTTP durumunu taşır")
    void S0_3_teknikKodlar_dogruHttpDurumunuTasir() {
        assertThat(CommonErrorCode.VALIDATION_FAILED.status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(CommonErrorCode.MALFORMED_REQUEST.status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(CommonErrorCode.INTERNAL_ERROR.status()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}