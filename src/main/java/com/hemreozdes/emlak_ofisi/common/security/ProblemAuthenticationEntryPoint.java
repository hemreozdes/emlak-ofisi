package com.hemreozdes.emlak_ofisi.common.security;

import com.hemreozdes.emlak_ofisi.common.error.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Kimliği doğrulanmamış istek korumalı bir kaynağa ulaştığında 401 ProblemDetail döner.
 * Spring'in varsayılanı (giriş sayfasına yönlendirme veya tarayıcı şifre penceresi) yerine geçer.
 */
@Component
class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(ProblemAuthenticationEntryPoint.class);

    private final ProblemResponseWriter writer;

    ProblemAuthenticationEntryPoint(ProblemResponseWriter writer) {
        this.writer = writer;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        // İstisna mesajı istemciye ve loga YAZILMAZ: kimlik bilgisiyle ilgili ayrıntı içerebilir
        log.debug("Kimlik doğrulama gerekli path={}", request.getRequestURI());
        writer.write(response, ProblemDetails.of(SecurityErrorCode.AUTH_UNAUTHENTICATED,
                "Bu işlem için giriş yapmalısınız.", request.getRequestURI()));
    }
}