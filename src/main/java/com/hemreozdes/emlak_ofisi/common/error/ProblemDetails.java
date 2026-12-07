package com.hemreozdes.emlak_ofisi.common.error;

import org.jspecify.annotations.Nullable;
import org.springframework.http.ProblemDetail;

import java.net.URI;

/**
 * Bütün hata yanıtları için tek ProblemDetail fabrikası.
 * Hem MVC katmanı (GlobalExceptionHandler) hem güvenlik katmanı (401/403 handler'ları) kullanır;
 * böylece iki katmanın ürettiği hatalar aynı biçimde olur ve biçim tek yerden değişir.
 */
public final class ProblemDetails {

    /** İstemcinin makine olarak okuduğu alan. */
    public static final String CODE = "code";
    /** Doğrulama hatalarında alan listesi. */
    public static final String ERRORS = "errors";
    /** 500'de yanıtı sunucu loguyla eşleştiren kimlik. */
    public static final String ERROR_ID = "errorId";

    private ProblemDetails() {
        // yalnızca statik metotlar; örneği oluşturulmaz
    }

    /**
     * Kodun HTTP durumuyla ProblemDetail üretir; "code" ve (varsa) "instance" alanlarını doldurur.
     *
     * @param errorCode durum ve kodun kaynağı
     * @param detail    istemciye gidecek Türkçe açıklama (kişisel veri içermez)
     * @param path      istek yolu; null ise instance boş kalır (sonradan doldurulabilir)
     */
    public static ProblemDetail of(ErrorCode errorCode, String detail, @Nullable String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.status(), detail);
        problem.setProperty(CODE, errorCode.code());
        problem.setInstance(safeUri(path));
        return problem;
    }

    /** Yol geçerli bir URI değilse null döner: hata yanıtı üretirken ikinci bir hata çıkmamalı. */
    public static @Nullable URI safeUri(@Nullable String path) {
        if (path == null) {
            return null;
        }
        try {
            return URI.create(path);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}