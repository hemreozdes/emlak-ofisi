package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.common.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * identity modülünün hata kodları (ACCOUNT_* öneki). Paket-özel: yalnızca bu modülün handler'ları kullanır.
 */
enum IdentityErrorCode implements ErrorCode {

    ACCOUNT_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED), // kullanıcı yok VEYA şifre yanlış: ayrım bilerek yapılmaz
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN);               // yalnızca şifre DOĞRUYSA döner (hesap durumu sızmaz)

    private final HttpStatus status;

    IdentityErrorCode(HttpStatus status) {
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