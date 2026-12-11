package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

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
}