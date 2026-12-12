package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

/**
 * Oturumdaki giriş yapmış kullanıcı. Oturumla birlikte veritabanına Java serileştirmesiyle yazılır.
 * Şifre özeti yalnızca doğrulama anında taşınır; ardından eraseCredentials ile silinir (K10: veritabanına yazılmaz).
 * Ad/soyad bilerek tutulmaz: kişisel veri oturumda saklanmaz, /me her çağrıda güncel hâlini employee'den okur.
 */
final class AccountPrincipal implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L; // sabit: alan EKLEMEK eski oturumlarla uyumlu kalır

    private final long accountId;
    private final long employeeId;
    private final String username;
    private final Role role;
    private final boolean active;
    private String passwordHash; // final değil: eraseCredentials sonrası null

    private AccountPrincipal(long accountId, long employeeId, String username, Role role,
                             boolean active, String passwordHash) {
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.username = username;
        this.role = role;
        this.active = active;
        this.passwordHash = passwordHash;
    }

    /** Hesaptan kimlik nesnesi üretir (yalnızca giriş doğrulaması için). */
    static AccountPrincipal from(Account account) {
        return new AccountPrincipal(account.getId(), account.getEmployeeId(), account.getUsername(),
                account.getRole(), account.isActive(), account.getPasswordHash());
    }

    /** Spring Security yetkisi: ROLE_ADMIN veya ROLE_EMPLOYEE (@PreAuthorize("hasRole('ADMIN')") bununla eşleşir). */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    /** Aktiflik. Kontrolü şifreden SONRA yapılır (IdentityConfig: hesap durumu sızmasın). */
    @Override
    public boolean isEnabled() {
        return active;
    }

    /** Doğrulamadan hemen sonra Spring çağırır: özet oturuma ve veritabanına taşınmaz. */
    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    long accountId() { return accountId; }
    long employeeId() { return employeeId; }
    Role role() { return role; }

    /** Loga düşerse kullanıcı adı ve özet görünmesin. */
    @Override
    public String toString() {
        return "AccountPrincipal[accountId=" + accountId + ", role=" + role + "]";
    }
}