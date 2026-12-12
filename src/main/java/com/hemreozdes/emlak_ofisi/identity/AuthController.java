package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Kimlik uçları. Giriş/çıkış Spring Security filtresinde (SecurityConfig); burada yalnızca "ben kimim".
 * Erişim: /api/** kuralı gereği yalnızca giriş yapmış kullanıcı (rol fark etmez).
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final CurrentAccountService currentAccountService;

    AuthController(CurrentAccountService currentAccountService) {
        this.currentAccountService = currentAccountService;
    }

    /**
     * Giriş yapmış kullanıcının güncel bilgisi.
     * errorOnInvalidType: oturumdaki kimlik AccountPrincipal değilse sessizce null vermek yerine hata verir
     * (yanlış yapılandırma 500 ile görünür olur, NullPointerException'a dönüşmez).
     */
    @GetMapping("/me")
    public CurrentUserDto me(@AuthenticationPrincipal(errorOnInvalidType = true) AccountPrincipal principal) {
        return currentAccountService.current(principal.accountId());
    }
}