package com.hemreozdes.emlak_ofisi.employee;

import java.time.Instant;

/**
 * Modül sınırını geçen çalışan verisi. Entity sınırı geçmez; diğer modüller ve HTTP yanıtı yalnızca bunu görür.
 */
public record EmployeeDto(
        long id,
        String firstName,
        String lastName,
        String email,
        boolean active,
        Instant createdAt) {

    /** Kişisel veri: kayıt yanlışlıkla loglanırsa yalnızca id görünsün. */
    @Override
    public String toString() {
        return "EmployeeDto[id=" + id + ", kişisel veri gizlendi]";
    }
}