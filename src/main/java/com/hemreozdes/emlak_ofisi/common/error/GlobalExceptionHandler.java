package com.hemreozdes.emlak_ofisi.common.error;

import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Bütün REST hatalarını tek biçime çevirir: RFC 9457 ProblemDetail + "code" alanı.
 *
 * GRASP - Pure Fabrication: Domain'de karşılığı olmayan, yalnızca teknik bir sorumluluk taşır.
 * Protected Variations: Modüller yeni ErrorCode ekledikçe bu sınıf değişmez.
 * ProblemDetail üretimi ProblemDetails fabrikasına devredilir (güvenlik katmanıyla ortak biçim).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Doğrulama hatasındaki tek bir alan ihlali. Reddedilen değer bilerek YOK: şifre gibi hassas bir veri olabilir. */
    public record FieldViolation(String field, String message) {
    }

    // ---------------------------------------------------------------- iş kuralı hataları

    /** İş kuralı ihlali: HTTP durumu ve kod, istisnanın taşıdığı ErrorCode'dan gelir (polimorfizm, instanceof yok). */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomain(DomainException ex, HttpServletRequest request) {
        ErrorCode errorCode = ex.errorCode();
        ProblemDetail problem = ProblemDetails.of(errorCode, ex.detail(), request.getRequestURI());
        // 4xx beklenen akıştır: debug seviyesi, logları şişirmez. Kişisel veri yazılmaz, yalnızca kod ve yol.
        log.debug("İş kuralı hatası code={} path={}", errorCode.code(), request.getRequestURI());
        return ResponseEntity.status(errorCode.status()).body(problem);
    }

    // ---------------------------------------------------------------- güvenlik istisnaları

    /**
     * Güvenlik istisnalarını YUTMA, olduğu gibi geri fırlat: 401/403 kararını Spring Security verir.
     * Bu metot olmasaydı aşağıdaki catch-all onları 500'e çevirir, yetki kontrolü sessizce bozulurdu (D-13).
     */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurity(RuntimeException ex) {
        throw ex;
    }

    // ---------------------------------------------------------------- beklenmeyen hatalar

    /**
     * Son savunma hattı: tahmin edilmeyen her hata 500 olur.
     * İstemciye yalnızca genel bir mesaj ve errorId gider; ayrıntı ve stack trace yalnızca sunucu logunda.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        String errorId = UUID.randomUUID().toString();
        CommonErrorCode errorCode = CommonErrorCode.INTERNAL_ERROR;
        ProblemDetail problem = ProblemDetails.of(errorCode,
                "Beklenmeyen bir hata oluştu. Destek için hata kimliğini iletin.", request.getRequestURI());
        problem.setProperty(ProblemDetails.ERROR_ID, errorId);
        log.error("Beklenmeyen hata errorId={} path={}", errorId, request.getRequestURI(), ex); // stack trace burada
        return ResponseEntity.status(errorCode.status()).body(problem);
    }

    // ---------------------------------------------------------------- Spring MVC hataları

    /** @Valid ihlali: 400 + hangi alanın neden geçersiz olduğu. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        CommonErrorCode errorCode = CommonErrorCode.VALIDATION_FAILED;
        ProblemDetail problem = ProblemDetails.of(errorCode, "İstek alanları geçersiz.", null); // instance aşağıda doldurulur
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new FieldViolation(fe.getField(),
                        Objects.requireNonNullElse(fe.getDefaultMessage(), "geçersiz")))
                .toList();
        problem.setProperty(ProblemDetails.ERRORS, violations);
        return handleExceptionInternal(ex, problem, headers, errorCode.status(), request);
    }

    /** Okunamayan gövde (bozuk JSON, yanlış tip): ayrıştırıcının iç mesajı istemciye ASLA gitmez. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        CommonErrorCode errorCode = CommonErrorCode.MALFORMED_REQUEST;
        ProblemDetail problem = ProblemDetails.of(errorCode, "İstek gövdesi okunamadı.", null);
        return handleExceptionInternal(ex, problem, headers, errorCode.status(), request);
    }

    /**
     * Spring MVC'nin ürettiği bütün hatalar buradan geçer (404, 405, 415 ve yukarıdaki iki metot).
     * Kod yoksa HTTP durumundan türetilir (HTTP_404); instance yoksa istek yolu eklenir.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        // instanceof bilinçli: body'nin türünü Spring'in imzası belirliyor (Object); polimorfizm mümkün değil
        if (response != null && response.getBody() instanceof ProblemDetail problem) {
            if (problem.getProperties() == null || !problem.getProperties().containsKey(ProblemDetails.CODE)) {
                problem.setProperty(ProblemDetails.CODE, "HTTP_" + statusCode.value());
            }
            if (problem.getInstance() == null && request instanceof ServletWebRequest servletRequest) {
                problem.setInstance(ProblemDetails.safeUri(servletRequest.getRequest().getRequestURI()));
            }
            log.debug("İstek hatası status={} code={}", statusCode.value(), problem.getProperties().get(ProblemDetails.CODE));
        }
        return response;
    }
}