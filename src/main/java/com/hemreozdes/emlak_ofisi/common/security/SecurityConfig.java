package com.hemreozdes.emlak_ofisi.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Güvenlik tabanı. Kurallar YUKARIDAN AŞAĞIYA okunur, ilk eşleşen kural uygulanır.
 * İlke: Veri taşıyan her şey (/api) her metotta korumalı. Yalnızca GET ile istenen statik arayüz
 * (dosyalar + SPA adresleri → index.html) açık; R9 (ArchUnit) veri dönen her ucun /api altında olmasını zorunlu kılar.
 * Giriş/çıkış handler'ları identity'dedir; burada yalnızca Spring arayüz türleriyle alınır (R5).
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    /**
     * İçerik güvenlik politikası: Sayfa yalnızca kendi sunucusundan script, stil ve görsel yükleyebilir.
     * XSS'e karşı ikinci savunma hattı: Saldırgan sayfaya script enjekte etse bile dışarıdan kod çekemez.
     */
    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'";

    static final String LOGIN_URL = "/api/auth/login";
    static final String LOGOUT_URL = "/api/auth/logout";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            ProblemAuthenticationEntryPoint authenticationEntryPoint,
                                            ProblemAccessDeniedHandler accessDeniedHandler,
                                            AuthenticationSuccessHandler loginSuccessHandler,
                                            AuthenticationFailureHandler loginFailureHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // 0. giriş/çıkış: istekleri filtre karşılar; kural açıkça belgelemek için (CSRF yine zorunlu)
                        .requestMatchers(HttpMethod.POST, LOGIN_URL, LOGOUT_URL).permitAll()
                        .requestMatchers("/api/**").authenticated()                       // 1. veri: her metotta korumalı
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()  // 2. ayrıntısız sağlık durumu
                        .requestMatchers("/actuator/**").authenticated()                  // 3. diğer actuator uçları kapalı
                        .requestMatchers("/error").permitAll()                            // 4. gerçek hatayı 401 ile gizleme
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()               // 5. arayüz: yalnızca GET, yalnızca dosya/index.html
                        .anyRequest().authenticated())                                    // 6. geri kalan her şey (POST /x vb.) kapalı
                .httpBasic(AbstractHttpConfigurer::disable)  // tarayıcı şifre penceresi çıkmasın
                // Giriş (karar A): form alanları username/password. loginPage verildiği için Spring'in HTML sayfası
                // üretilmez; /giris SPA rotasıdır. Yönlendirme yok: yanıtları identity'nin handler'ları yazar.
                .formLogin(form -> form
                        .loginPage("/giris")
                        .loginProcessingUrl(LOGIN_URL)
                        .successHandler(loginSuccessHandler)   // 204
                        .failureHandler(loginFailureHandler))  // 401 / 403 / 500 ProblemDetail
                // Çıkış: yalnızca POST (CSRF açıkken Spring'in varsayılanı). Oturum silinir; Spring Session
                // SESSION cookie'sini kendisi sona erdirir (Max-Age=0), test bunu kanıtlar.
                .logout(logout -> logout
                        .logoutUrl(LOGOUT_URL)
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // SPA "girişten sonra şu sayfaya dön" bilgisini kendi tutar. Spring'in tutması her anonim istekte
                // veritabanında oturum açılması demektir (tarama/DoS maliyeti): kapalı.
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)  // 401 → ProblemDetail (formLogin yönlendirmesini ezer)
                        .accessDeniedHandler(accessDeniedHandler))           // 403 → ProblemDetail
                // CSRF (SPA kalıbı): token XSRF-TOKEN cookie'sinde, istemci X-XSRF-TOKEN başlığıyla geri gönderir.
                // Cookie JS tarafından okunabilir (bilinçli): token kimlik bilgisi değildir; SESSION cookie'si HttpOnly kalır.
                .csrf(csrf -> csrf.spa());
        return http.build();
    }
}