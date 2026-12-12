package com.hemreozdes.emlak_ofisi.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Güvenlik tabanı. Kurallar YUKARIDAN AŞAĞIYA okunur, ilk eşleşen kural uygulanır.
 * İlke: Veri taşıyan her şey (/api) her metotta korumalı. Yalnızca GET ile istenen statik arayüz
 * (dosyalar + SPA adresleri → index.html) açık; R9 (ArchUnit) veri dönen her ucun /api altında olmasını zorunlu kılar.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    /**
     * İçerik güvenlik politikası: Sayfa yalnızca kendi sunucusundan script, stil ve görsel yükleyebilir.
     * XSS'e karşı ikinci savunma hattı: Saldırgan sayfaya script enjekte etse bile dışarıdan kod çekemez.
     */
    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            ProblemAuthenticationEntryPoint authenticationEntryPoint,
                                            ProblemAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/**").authenticated()                       // 1. veri: her metotta korumalı
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()  // 2. ayrıntısız sağlık durumu
                        .requestMatchers("/actuator/**").authenticated()                  // 3. diğer actuator uçları kapalı
                        .requestMatchers("/error").permitAll()                            // 4. gerçek hatayı 401 ile gizleme
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()               // 5. arayüz: yalnızca GET, yalnızca dosya/index.html
                        .anyRequest().authenticated())                                    // 6. geri kalan her şey (POST /x vb.) kapalı
                .httpBasic(AbstractHttpConfigurer::disable)  // tarayıcı şifre penceresi çıkmasın
                .formLogin(AbstractHttpConfigurer::disable)  // Spring'in hazır giriş sayfası çıkmasın
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)  // 401 → ProblemDetail
                        .accessDeniedHandler(accessDeniedHandler))           // 403 → ProblemDetail
                // CSRF (SPA kalıbı): token XSRF-TOKEN cookie'sinde, istemci X-XSRF-TOKEN başlığıyla geri gönderir.
                // Cookie JS tarafından okunabilir (bilinçli): token kimlik bilgisi değildir; SESSION cookie'si HttpOnly kalır.
                // Spring girişte ve çıkışta token'ı yeniler (oturum sabitleme ile aynı mantık).
                .csrf(csrf -> csrf.spa());
        return http.build();
    }
}