package com.hemreozdes.emlak_ofisi.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Giriş hesabı. Bir çalışana bağlıdır (yalnızca employeeId; employee modülünün entity'si görülmez, R3).
 * HAM ŞİFRE GÖRMEZ: yalnızca özet (hash) alır; özetleme servisteki PasswordEncoder'ın işi.
 * GRASP - Information Expert: Kullanıcı adının biçim kuralını hesabın kendisi bilir.
 */
@Entity
@Table(name = "account")
class Account {

    /** Kullanıcı adı kuralı (V2'deki CHECK ile birebir aynı). */
    static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._-]{3,50}$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false, updatable = false) // hesap başka çalışana taşınamaz
    private Long employeeId;

    @Column(name = "username", nullable = false, length = 50, unique = true)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Yalnızca JPA için. */
    protected Account() {
    }

    private Account(long employeeId, String username, String passwordHash, Role role, Instant now) {
        this.employeeId = employeeId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = true;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Yeni hesap oluşturur.
     *
     * @param passwordHash PasswordEncoder çıktısı ("{bcrypt}..."); ham şifre verilirse reddedilir
     * @throws IllegalArgumentException kullanıcı adı kurala uymuyorsa veya özet geçersizse
     */
    static Account create(long employeeId, String username, String passwordHash, Role role, Instant now) {
        return new Account(
                employeeId,
                normalizeUsername(username),
                requireEncoded(passwordHash),
                Objects.requireNonNull(role, "role boş olamaz"),
                Objects.requireNonNull(now, "now boş olamaz"));
    }

    /**
     * Kullanıcı adını kırpar, küçük harfe çevirir (Locale.ROOT; R6) ve kurala göre doğrular.
     * Hata mesajı kullanıcı adının kendisini içermez (log ve yanıtlara sızmasın).
     */
    static String normalizeUsername(String rawUsername) {
        if (rawUsername == null || rawUsername.isBlank()) {
            throw new IllegalArgumentException("Kullanıcı adı boş olamaz.");
        }
        String normalized = rawUsername.trim().toLowerCase(Locale.ROOT);
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Kullanıcı adı 3–50 karakter olmalı ve yalnızca a-z, 0-9, nokta, alt çizgi, tire içermeli.");
        }
        return normalized;
    }

    /** DelegatingPasswordEncoder çıktısı "{algoritma}" ile başlar; başlamıyorsa ham şifre verilmiş olabilir. */
    private static String requireEncoded(String passwordHash) {
        if (passwordHash == null || !passwordHash.startsWith("{")) {
            throw new IllegalArgumentException("passwordHash özetlenmiş olmalı (PasswordEncoder çıktısı).");
        }
        return passwordHash;
    }

    // Paket-özel erişim metotları (S1-4'te giriş doğrulaması kullanacak)
    Long getId() { return id; }
    Long getEmployeeId() { return employeeId; }
    String getUsername() { return username; }
    String getPasswordHash() { return passwordHash; }
    Role getRole() { return role; }
    boolean isActive() { return active; }
    Instant getCreatedAt() { return createdAt; }
}