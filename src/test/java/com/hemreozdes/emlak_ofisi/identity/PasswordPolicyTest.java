package com.hemreozdes.emlak_ofisi.identity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Şifre kuralının sınır değer testleri (6 ve 72 baytın iki yanı).
 */
class PasswordPolicyTest {

    @Test
    @DisplayName("S1-3 K5: ASCII sınırları — 5 ve 73 bayt reddedilir, 6 ve 72 bayt kabul edilir")
    void S1_3_asciiSinirlari() {
        assertThatThrownBy(() -> PasswordPolicy.validate("a".repeat(5))).isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> PasswordPolicy.validate("a".repeat(6))).doesNotThrowAnyException();
        assertThatCode(() -> PasswordPolicy.validate("a".repeat(72))).doesNotThrowAnyException();
        assertThatThrownBy(() -> PasswordPolicy.validate("a".repeat(73))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("S1-3 K5: Türkçe karakterler 2 bayt sayılır — 36 'ş' (72 bayt) kabul, 37 'ş' (74 bayt) red")
    void S1_3_turkceKarakterler_baytOlarakSayilir() {
        assertThatCode(() -> PasswordPolicy.validate("ş".repeat(36))).doesNotThrowAnyException();
        assertThatThrownBy(() -> PasswordPolicy.validate("ş".repeat(37)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("74 bayt");
    }

    @Test
    @DisplayName("S1-3 K5: boş şifre reddedilir; hata mesajı şifrenin kendisini içermez")
    void S1_3_bosSifreVeMesaj() {
        assertThatThrownBy(() -> PasswordPolicy.validate("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("kisa1"))
                .isInstanceOf(IllegalArgumentException.class)
                .message().doesNotContain("kisa1");
    }
}