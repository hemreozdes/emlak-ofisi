package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.common.error.CommonErrorCode;
import com.hemreozdes.emlak_ofisi.common.error.ProblemDetails;
import com.hemreozdes.emlak_ofisi.common.security.ProblemResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Başarısız giriş → ProblemDetail. Framework istisnalarını API hata kodlarına çeviren sınır noktası
 * (bu istisnalar Spring'in sınıfları; polimorfik metot eklenemez, tür eşlemesi bilinçli).
 * - BadCredentials → 401 ACCOUNT_INVALID_CREDENTIALS (bilinmeyen kullanıcı da buraya düşer)
 * - Disabled       → 403 ACCOUNT_DISABLED (sağlayıcı yalnızca şifre doğruysa fırlatır)
 * - diğerleri      → 500 INTERNAL_ERROR + errorId (ör. veritabanı erişilemez: kullanıcıya "şifre yanlış" denmez)
 * Loglara kullanıcı adı ve şifre YAZILMAZ (K10).
 */
@Component
class LoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(LoginFailureHandler.class);

    private final ProblemResponseWriter writer;

    LoginFailureHandler(ProblemResponseWriter writer) {
        this.writer = writer;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String path = request.getRequestURI();
        ProblemDetail problem = switch (exception) {
            case DisabledException e -> {
                log.info("Giriş reddedildi: pasif hesap");
                yield ProblemDetails.of(IdentityErrorCode.ACCOUNT_DISABLED,
                        "Hesabınız pasif. Yöneticinizle görüşün.", path);
            }
            case BadCredentialsException e -> {
                log.info("Giriş başarısız: kullanıcı adı veya şifre hatalı");
                yield ProblemDetails.of(IdentityErrorCode.ACCOUNT_INVALID_CREDENTIALS,
                        "Kullanıcı adı veya şifre hatalı.", path);
            }
            default -> {
                String errorId = UUID.randomUUID().toString(); // yanıtı sunucu loguyla eşleştirir
                log.error("Giriş sırasında sistem hatası errorId={}", errorId, exception);
                ProblemDetail internal = ProblemDetails.of(CommonErrorCode.INTERNAL_ERROR,
                        "Beklenmeyen bir hata oluştu.", path);
                internal.setProperty(ProblemDetails.ERROR_ID, errorId);
                yield internal;
            }
        };
        writer.write(response, problem);
    }
}