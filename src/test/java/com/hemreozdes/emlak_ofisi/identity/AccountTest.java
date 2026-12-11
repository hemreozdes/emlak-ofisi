package com.hemreozdes.emlak_ofisi.identity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Account entity'sinin birim testleri. Spring ve veritabanı açılmaz.
 */
class AccountTest {

    private static final Instant NOW = Instant.parse("2026-12-11T17:00:00Z");
    private static final String HASH = "{bcrypt}$2a$10$ornekozetornekozetornekozetornekozetornekozetornekoze";

    @Test
    @DisplayName("S1-3 K6: kullanıcı adı kırpılır ve küçük harfe çevrilir; hesap aktif ADMIN başlar")
    void S1_3_create_normalizeEder() {
        Account account = Account.create(7L, "  Ali.Admin ", HASH, Role.ADMIN, NOW);

        assertThat(account.getUsername()).isEqualTo("ali.admin");
        assertThat(account.getEmployeeId()).isEqualTo(7L);
        assertThat(account.getRole()).isEqualTo(Role.ADMIN);
        assertThat(account.isActive()).isTrue();
        assertThat(account.getPasswordHash()).isEqualTo(HASH);
    }

    @Test
    @DisplayName("S1-3 K6: kullanıcı adı Türkçe yerel ayardan etkilenmez (D-03)")
    void S1_3_kullaniciAdi_turkceYerelAyardanBagimsiz() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(Account.normalizeUsername("ADMIN")).isEqualTo("admin"); // "admın" değil
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    @DisplayName("S1-3 K6: kurala uymayan kullanıcı adları reddedilir; mesaj kullanıcı adını içermez")
    void S1_3_gecersizKullaniciAdi_reddedilir() {
        List<String> invalid = List.of("ab", "ali admin", "ali@ofis", "a".repeat(51), "çağrı", "[admin]");
        for (String username : invalid) {
            assertThatThrownBy(() -> Account.normalizeUsername(username))
                    .as("reddedilmeliydi: %s", username)
                    .isInstanceOf(IllegalArgumentException.class)
                    .message().doesNotContain(username.trim());
        }
    }

    @Test
    @DisplayName("S1-3 K5: ham şifre hesaba verilemez (yalnızca özet kabul edilir)")
    void S1_3_hamSifre_reddedilir() {
        assertThatThrownBy(() -> Account.create(7L, "ali", "duz-sifre-123", Role.ADMIN, NOW))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("özetlenmiş")
                .message().doesNotContain("duz-sifre-123");
    }
}