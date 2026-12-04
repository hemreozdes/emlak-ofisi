package com.hemreozdes.emlak_ofisi.common.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DomainException'ın sözleşme testleri. Spring bağlamı açılmaz.
 */
class DomainExceptionTest {

    @Test
    @DisplayName("S0-3: istisna kodu, durumu ve açıklamayı taşır")
    void S0_3_istisna_koduDurumuVeAciklamayiTasir() {
        DomainException ex = new DomainException(CommonErrorCode.VALIDATION_FAILED, "Alan geçersiz.");

        assertThat(ex.errorCode()).isEqualTo(CommonErrorCode.VALIDATION_FAILED);
        assertThat(ex.errorCode().status()).isEqualTo(HttpStatus.BAD_REQUEST); // durum koddan gelir
        assertThat(ex.detail()).isEqualTo("Alan geçersiz.");
        assertThat(ex.getMessage()).isEqualTo("Alan geçersiz."); // loglarda görünen mesaj aynı
    }

    @Test
    @DisplayName("S0-3: istisna unchecked'tır; @Transactional geri alma yapar")
    void S0_3_istisna_uncheckedOldugundanGeriAlmaTetikler() {
        assertThat(new DomainException(CommonErrorCode.INTERNAL_ERROR, "x"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("S0-3: kodsuz istisna oluşturulamaz")
    void S0_3_kodsuzIstisna_reddedilir() {
        assertThatThrownBy(() -> new DomainException(null, "açıklama"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("errorCode");
    }

    @Test
    @DisplayName("S0-3: açıklamasız istisna oluşturulamaz")
    void S0_3_aciklamasizIstisna_reddedilir() {
        assertThatThrownBy(() -> new DomainException(CommonErrorCode.INTERNAL_ERROR, "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("detail");
    }
}