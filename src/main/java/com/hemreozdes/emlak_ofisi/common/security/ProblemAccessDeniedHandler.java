package com.hemreozdes.emlak_ofisi.common.security;

import com.hemreozdes.emlak_ofisi.common.error.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 403 ProblemDetail döner. İki ayrı durumu ayırt eder:
 * - CSRF reddi (token eksik/eşleşmiyor): AUTH_CSRF_INVALID; istemci sayfayı yenileyip yeni token alabilir.
 * - Yetki reddi (kimlik var, rol yetmiyor): AUTH_ACCESS_DENIED.
 * Tek bir tür kontrolü yapılıyor (zincir değil). Üçüncü bir durum çıkarsa Spring'in
 * DelegatingAccessDeniedHandler'ına (türe göre eşleme) geçilir.
 */
@Component
class ProblemAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(ProblemAccessDeniedHandler.class);

    private final ProblemResponseWriter writer;

    ProblemAccessDeniedHandler(ProblemResponseWriter writer) {
        this.writer = writer;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        if (accessDeniedException instanceof CsrfException) {
            // Token değeri loga yazılmaz; yalnızca yol
            log.info("CSRF reddi path={}", request.getRequestURI());
            writer.write(response, ProblemDetails.of(SecurityErrorCode.AUTH_CSRF_INVALID,
                    "Güvenlik anahtarı geçersiz veya eksik. Sayfayı yenileyip tekrar deneyin.",
                    request.getRequestURI()));
            return;
        }
        // Yetki reddi güvenlik açısından anlamlıdır: info seviyesi. Kullanıcı adı yazılmaz (kişisel veri)
        log.info("Erişim reddedildi path={}", request.getRequestURI());
        writer.write(response, ProblemDetails.of(SecurityErrorCode.AUTH_ACCESS_DENIED,
                "Bu işlem için yetkiniz yok.", request.getRequestURI()));
    }
}