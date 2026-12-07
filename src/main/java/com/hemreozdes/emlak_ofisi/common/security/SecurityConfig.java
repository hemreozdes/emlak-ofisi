package com.hemreozdes.emlak_ofisi.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Güvenlik tabanı: açıkça izin verilmeyen hiçbir şeye erişilemez (deny by default).
 * Giriş mekanizması (oturum + cookie) Sprint 1'de eklenecek; o zamana kadar korumalı her istek 401 döner.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    /** Kimlik doğrulama gerektirmeyen statik arayüz dosyaları (React derlemesi S0-6'da buradan servis edilecek). */
    private static final String[] PUBLIC_STATIC = {"/", "/index.html", "/assets/**", "/favicon.svg", "/icons.svg"};

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            ProblemAuthenticationEntryPoint authenticationEntryPoint,
                                            ProblemAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll() // ayrıntısız sağlık durumu
                        .requestMatchers(HttpMethod.GET, PUBLIC_STATIC).permitAll()
                        // Spring'in hata sayfası: izin verilmezse açık bir yoldaki hata da 401'e dönüşür ve gerçek hata gizlenir
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())                                 // geri kalan HER ŞEY kapalı
                .httpBasic(AbstractHttpConfigurer::disable)  // tarayıcı şifre penceresi çıkmasın
                .formLogin(AbstractHttpConfigurer::disable)  // Spring'in hazır giriş sayfası çıkmasın
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)  // 401 → ProblemDetail
                        .accessDeniedHandler(accessDeniedHandler));          // 403 → ProblemDetail
        // CSRF varsayılan olarak AÇIK kalır; SPA ile token akışı Sprint 1'de oturumla birlikte tasarlanacak (backlog)
        return http.build();
    }

    /**
     * Boş kullanıcı deposu. Bu bean olmasaydı Spring Boot açılışta rastgele bir şifre üretip LOGA YAZARDI
     * ("şifre asla loglanmaz" kuralı ihlali). Sprint 1'de gerçek kullanıcı deposuyla değiştirilecek.
     */
    @Bean
    UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager(); // içinde hiç kullanıcı yok: kimse giriş yapamaz
    }
}