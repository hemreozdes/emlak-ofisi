package com.hemreozdes.emlak_ofisi.identity;

import java.nio.charset.StandardCharsets;

/**
 * Şifre kuralı: 6–72 BAYT (UTF-8). Üst sınır BCrypt'ten gelir: algoritma 72 bayttan sonrasını işlemez
 * (eski sürümler sessizce keser, yeni Spring Security hata fırlatır). Türkçe karakterler 2 bayt sayılır:
 * 37 tane "ş" 37 karakter ama 74 bayttır.
 * GRASP - Pure Fabrication: Kural ne Account'a (şifreyi görmez) ne servise ait; tek yerde, test edilebilir.
 */
final class PasswordPolicy {

    static final int MIN_BYTES = 6;
    static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * @throws IllegalArgumentException kural ihlalinde. Mesaj şifrenin kendisini ASLA içermez.
     */
    static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Şifre boş olamaz.");
        }
        int bytes = rawPassword.getBytes(StandardCharsets.UTF_8).length;
        if (bytes < MIN_BYTES || bytes > MAX_BYTES) {
            throw new IllegalArgumentException("Şifre " + MIN_BYTES + "–" + MAX_BYTES
                    + " bayt olmalı (Türkçe karakterler 2 bayt sayılır); şu an " + bytes + " bayt.");
        }
    }
}