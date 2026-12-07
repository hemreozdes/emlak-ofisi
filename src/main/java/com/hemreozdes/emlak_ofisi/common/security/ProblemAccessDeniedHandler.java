package com.hemreozdes.emlak_ofisi.common.security;

import com.hemreozdes.emlak_ofisi.common.error.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Kimliği doğrulanmış ama yetkisi olmayan kullanıcıya 403 ProblemDetail döner.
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
        // Yetki reddi güvenlik açısından anlamlıdır: info seviyesi. Kullanıcı adı yazılmaz (kişisel veri)
        log.info("Erişim reddedildi path={}", request.getRequestURI());
        writer.write(response, ProblemDetails.of(SecurityErrorCode.AUTH_ACCESS_DENIED,
                "Bu işlem için yetkiniz yok.", request.getRequestURI()));
    }
}