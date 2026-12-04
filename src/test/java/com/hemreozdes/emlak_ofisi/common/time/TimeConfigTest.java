package com.hemreozdes.emlak_ofisi.common.time;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Zaman kaynağının ortamdan bağımsız olduğunu doğrular. Spring bağlamı açılmaz.
 */
class TimeConfigTest {

    @Test
    @DisplayName("S0-4: uygulama saati makinenin ayarından bağımsız olarak UTC'dir")
    void S0_4_clock_utcdir() {
        assertThat(new TimeConfig().clock().getZone()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    @DisplayName("S0-4: ofis saat dilimi Europe/Istanbul'dur")
    void S0_4_ofisSaatDilimi_istanbuldur() {
        assertThat(TimeConfig.OFFICE_ZONE).isEqualTo(ZoneId.of("Europe/Istanbul"));
    }
}