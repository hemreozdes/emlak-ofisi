package com.hemreozdes.emlak_ofisi.employee;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Employee entity'sinin birim testleri. Spring ve veritabanı açılmaz.
 */
class EmployeeTest {

    private static final Instant NOW = Instant.parse("2026-12-11T17:00:00Z");

    @Test
    @DisplayName("S1-2 K2: adlar kırpılır, e-posta küçük harfe çevrilir, çalışan aktif başlar")
    void S1_2_create_normalizeEderVeAktifBaslatir() {
        Employee employee = Employee.create("  Ali ", " Yılmaz  ", "  Ali.Yilmaz@Ofis.COM ", NOW);

        assertThat(employee.getFirstName()).isEqualTo("Ali");
        assertThat(employee.getLastName()).isEqualTo("Yılmaz");   // Türkçe karakter korunur (yalnızca kırpılır)
        assertThat(employee.getEmail()).isEqualTo("ali.yilmaz@ofis.com");
        assertThat(employee.isActive()).isTrue();
        assertThat(employee.getCreatedAt()).isEqualTo(NOW);
        assertThat(employee.getUpdatedAt()).isEqualTo(NOW);
        assertThat(employee.getId()).isNull();                    // id'yi veritabanı verir
    }

    @Test
    @DisplayName("S1-2 K2: e-posta normalizasyonu Türkçe yerel ayardan etkilenmez (D-03)")
    void S1_2_normalizeEmail_turkceYerelAyardanBagimsiz() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR")); // senin makinenin ayarı
            assertThat(Employee.normalizeEmail("ADMIN@OFIS.COM")).isEqualTo("admin@ofis.com"); // "admın" değil
        } finally {
            Locale.setDefault(original); // diğer testleri etkilemesin
        }
    }

    @Test
    @DisplayName("S1-2: boş alanla çalışan oluşturulamaz (son savunma hattı)")
    void S1_2_bosAlan_reddedilir() {
        assertThatThrownBy(() -> Employee.create(" ", "Yılmaz", "a@b.com", NOW))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("firstName");
        assertThatThrownBy(() -> Employee.create("Ali", null, "a@b.com", NOW))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("lastName");
        assertThatThrownBy(() -> Employee.create("Ali", "Yılmaz", "", NOW))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("email");
    }

    @Test
    @DisplayName("S1-2: zaman verilmeden çalışan oluşturulamaz")
    void S1_2_zamansiz_reddedilir() {
        assertThatThrownBy(() -> Employee.create("Ali", "Yılmaz", "a@b.com", null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("now");
    }
}