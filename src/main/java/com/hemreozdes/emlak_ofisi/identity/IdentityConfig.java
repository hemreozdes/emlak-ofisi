package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;

/**
 * identity modülünün altyapı ayarları.
 */
@Configuration(proxyBeanMethods = false)
class IdentityConfig {

    /**
     * Şifre özetleyici (onaylanan karar: Delegating). Çıktı "{bcrypt}$2a$..." biçimindedir: önekteki algoritma adı
     * sayesinde ileride daha güçlü bir algoritmaya geçilirse eski şifreler çalışmaya devam eder,
     * yenileri yeni algoritmayla saklanır; kimseden şifre sıfırlaması istenmez.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // varsayılan: bcrypt
    }
    /**
     * Giriş doğrulaması: Spring'in standart sağlayıcısı, iki kritik ayarla.
     * - Bilinmeyen kullanıcıda da sahte bir şifre karşılaştırması yapar (zamanlama koruması, hazır gelir) ve
     *   "kullanıcı yok" ile "şifre yanlış"ı aynı hataya çevirir (hideUserNotFoundExceptions varsayılan: true).
     * - AKTİFLİK, ŞİFRE DOĞRULANDIKTAN SONRA kontrol edilir: Spring varsayılan olarak şifreden önce bakar; bu,
     *   yanlış şifreyle bile "hesap var ve pasif" bilgisini sızdırırdı. ACCOUNT_DISABLED yalnızca şifre doğruysa döner.
     */
    @Bean
    DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
                                                     PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> {
            // bilinçli olarak boş: şifre doğrulanmadan hesap durumu hakkında hiçbir sinyal verilmez
        });
        provider.setPostAuthenticationChecks(user -> {
            if (!user.isEnabled()) {
                throw new DisabledException("Hesap pasif."); // yalnızca şifre doğruysa buraya gelinir
            }
        });
        return provider;
    }
}