package com.hemreozdes.emlak_ofisi.identity;

/**
 * Giriş yapmış kullanıcının kendi bilgisi (GET /api/auth/me). Arayüzün tek kullanıcı bilgisi kaynağı (karar: giriş 204).
 * role metin: identity.Role paket-özel kalır; istemci "ADMIN" / "EMPLOYEE" görür (yetki listesi değil, D-27).
 * toString maskeli: kullanıcı adı ve ad/soyad loga düşmesin.
 */
public record CurrentUserDto(long accountId, long employeeId, String username,
                             String firstName, String lastName, String role) {

    @Override
    public String toString() {
        return "CurrentUserDto[accountId=" + accountId + ", role=" + role + "]";
    }
}