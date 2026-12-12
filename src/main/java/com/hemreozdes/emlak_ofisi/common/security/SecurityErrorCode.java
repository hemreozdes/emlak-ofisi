package com.hemreozdes.emlak_ofisi.common.security;

import com.hemreozdes.emlak_ofisi.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Güvenlik zincirinin ürettiği hata kodları. Kimlik doğrulama modüllerden bağımsız bir altyapı
 * konusu olduğu için common'da durur (R5: common hiçbir modüle bağımlı değil).
 * Paket-özel: Yalnızca bu paketteki handler'lar kullanır.
 */
enum SecurityErrorCode implements ErrorCode {

    AUTH_UNAUTHENTICATED(HttpStatus.UNAUTHORIZED), // kimlik yok veya geçersiz → 401
    AUTH_ACCESS_DENIED(HttpStatus.FORBIDDEN),      // kimlik var, yetki yok → 403
    AUTH_CSRF_INVALID(HttpStatus.FORBIDDEN);       // CSRF token'ı eksik veya eşleşmiyor → 403 (yetkiden ayrı)

    private final HttpStatus status;

    SecurityErrorCode(HttpStatus status) {
        this.status = status;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public HttpStatus status() {
        return status;
    }
}