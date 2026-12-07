package com.hemreozdes.emlak_ofisi.common.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Metot seviyesinde yetki kontrolünü (@PreAuthorize) açar.
 * Bu açık olmazsa @PreAuthorize HİÇBİR HATA VERMEDEN yok sayılır ve yetki kontrolü
 * sessizce devre dışı kalır. Entegrasyon testi bu yüzden denyAll ile açık olduğunu kanıtlar.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class MethodSecurityConfig {
}