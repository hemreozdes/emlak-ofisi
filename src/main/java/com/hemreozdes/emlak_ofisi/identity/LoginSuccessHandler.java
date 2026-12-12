package com.hemreozdes.emlak_ofisi.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Başarılı giriş: 204 (gövde yok). Kullanıcı bilgisini arayüz ardından GET /api/auth/me ile alır
 * (karar: tek kaynak). common.security bu sınıfı tanımaz; Spring arayüzü üzerinden alır (R5).
 * Oturum kimliğinin yenilenmesi (session fixation) ve oturuma yazma Spring tarafından bu metottan ÖNCE yapılır.
 */
@Component
class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginSuccessHandler.class);

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) {
        if (authentication.getPrincipal() instanceof AccountPrincipal principal) {
            log.info("Giriş başarılı accountId={}", principal.accountId()); // yalnızca id: kullanıcı adı loglanmaz
        }
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}