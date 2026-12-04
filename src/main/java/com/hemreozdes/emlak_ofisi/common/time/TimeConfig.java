package com.hemreozdes.emlak_ofisi.common.time;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Uygulamanın tek zaman kaynağı.
 * Kural R7 (ArchUnit): Kod "şimdi"yi asla LocalDateTime.now() / Instant.now() ile değil,
 * enjekte edilen bu Clock'tan okur. Gerekçe: Testlerde sabit bir saat verilebilir; "dün/bugün" ve
 * "geciken" hesapları çalıştığı makinenin saatinden ve saat diliminden bağımsız hâle gelir.
 */
@Configuration(proxyBeanMethods = false) // bean'ler birbirini çağırmıyor; proxy gereksiz, açılış hızlanır
public class TimeConfig {

    /** İş kurallarındaki gün sınırı ("dün", "bugün", "geciken") bu saat dilimine göre hesaplanır. */
    public static final ZoneId OFFICE_ZONE = ZoneId.of("Europe/Istanbul");

    /** Zaman UTC saklanır (kısıt 9): makinenin saat dilimi ayarı ne olursa olsun sonuç değişmez. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}