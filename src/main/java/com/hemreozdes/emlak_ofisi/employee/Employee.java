package com.hemreozdes.emlak_ofisi.employee;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Ofis çalışanı. Paket-özel: modül dışına çıkmaz; diğer modüller yalnızca EmployeeDto görür.
 * Setter yok (kısıt): durum yalnızca fabrika metodu ve ileride domain metotlarıyla (deactivate) değişir.
 *
 * GRASP - Information Expert + Creator: Kendi verisini doğru biçimde oluşturma bilgisi (kırpma, e-posta
 * normalizasyonu) verinin sahibinde durur; servis bu kuralları tekrar etmez.
 */
@Entity
@Table(name = "employee")
class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // veritabanı üretir (GENERATED ALWAYS AS IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email", nullable = false, length = 254, unique = true)
    private String email;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version // eşzamanlı güncellemede ikinci yazan çakışma alır (iyimser kilit)
    @Column(name = "version", nullable = false)
    private long version;

    /** Yalnızca JPA için: veritabanından okurken nesneyi oluşturur. Uygulama kodu kullanmaz. */
    protected Employee() {
    }

    private Employee(String firstName, String lastName, String email, Instant now) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.active = true;     // yeni çalışan her zaman aktif başlar
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Yeni çalışan oluşturur. Adlar kırpılır, e-posta normalize edilir (bkz. normalizeEmail).
     *
     * @param now "şimdi"; servis Clock'tan verir (R7: entity saati kendisi okumaz)
     * @throws IllegalArgumentException alanlardan biri boşsa (DTO doğrulaması atlanırsa son savunma)
     */
    static Employee create(String firstName, String lastName, String email, Instant now) {
        return new Employee(
                requireText(firstName, "firstName").trim(),
                requireText(lastName, "lastName").trim(),
                normalizeEmail(email),
                Objects.requireNonNull(now, "now boş olamaz"));
    }

    /**
     * E-postayı karşılaştırılabilir biçime getirir: kırpılır ve küçük harfe çevrilir.
     * Locale.ROOT zorunlu (R6, D-03): Türkçe yerel ayarda "ADMIN".toLowerCase() = "admın" olurdu.
     * Servis, benzersizlik kontrolünde aynı kuralı kullansın diye ayrı metot.
     */
    static String normalizeEmail(String email) {
        return requireText(email, "email").trim().toLowerCase(Locale.ROOT);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " boş olamaz");
        }
        return value;
    }

    // Erişim metotları paket-özel: mapper ve servis kullanır, modül dışı göremez.
    Long getId() { return id; }
    String getFirstName() { return firstName; }
    String getLastName() { return lastName; }
    String getEmail() { return email; }
    boolean isActive() { return active; }
    Instant getCreatedAt() { return createdAt; }
    Instant getUpdatedAt() { return updatedAt; }
}