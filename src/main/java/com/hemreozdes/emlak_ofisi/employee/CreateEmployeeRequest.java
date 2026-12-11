package com.hemreozdes.emlak_ofisi.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Yeni çalışan isteği. Hem HTTP gövdesi hem diğer modüllerin facade çağrısı için kullanılır.
 * Sınırlar veritabanı sütunlarıyla aynı (V1): uzun değer veritabanına ulaşmadan 400 alır.
 */
public record CreateEmployeeRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 254) String email) {

    /** Kişisel veri: kayıt yanlışlıkla loglanırsa ad ve e-posta görünmesin. */
    @Override
    public String toString() {
        return "CreateEmployeeRequest[kişisel veri gizlendi]";
    }
}