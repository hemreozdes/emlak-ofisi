package com.hemreozdes.emlak_ofisi.common.error;

import org.springframework.http.HttpStatus;

/**
 * Hiçbir modüle ait olmayan, yalnızca teknik hata kodları.
 * Kural (yasak 7): common içinde domain kodu tutulmaz; "müşteri bulunamadı" gibi kodlar kendi modülünde yaşar.
 */
public enum CommonErrorCode implements ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),           // istek alanları doğrulama kurallarını geçemedi
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),           // istek gövdesi okunamadı (bozuk JSON, yanlış tip)
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);    // beklenmeyen hata; ayrıntı yalnızca sunucu logunda

    private final HttpStatus status;

    CommonErrorCode(HttpStatus status) {
        this.status = status;
    }

    /** Kod, enum sabitinin adıdır: elle yazılan metin olmadığı için yazım hatası riski yoktur. */
    @Override
    public String code() {
        return name();
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}