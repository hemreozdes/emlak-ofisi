package com.hemreozdes.emlak_ofisi.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Oturum cookie'si (SESSION) açıkça burada tanımlanır (S1-4 K1, D-30).
 * Neden yaml değil: Boot 4.2'de server.servlet.session.cookie.* ayarlarının Spring Session cookie'sine
 * UYGULANMADIĞI gözlendi (ayarlar okunuyor, cookie bayraksız yazılıyordu). Spring Session'ın belgelenmiş
 * yöntemi bir CookieSerializer bean'idir; bayraklar kodda görünür ve LoginLogoutIntegrationTest K1 ile korunur.
 * Bean adı Boot'unkinden farklı: Boot geri çekilmezse iki bean çakışır ve açılış hata verir (sessiz kalmaz).
 */
@Configuration(proxyBeanMethods = false)
class SessionCookieConfig {

    @Bean
    CookieSerializer sessionCookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("SESSION");
        serializer.setCookiePath("/");
        serializer.setUseHttpOnlyCookie(true); // JS okuyamaz: XSS ile oturum çalınamaz
        serializer.setUseSecureCookie(true);   // her ortamda (karar); tarayıcılar http://localhost'u güvenli sayar, S1-5'te doğrulanacak
        serializer.setSameSite("Lax");         // başka siteden gelen POST'larda cookie gitmez (CSRF'e ek savunma)
        return serializer;
    }
}