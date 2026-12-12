package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Hesap tablosuna erişim. Paket-özel: başka modüller göremez.
 */
interface AccountRepository extends JpaRepository<Account, Long> {

    /** Bu rolde aktif hesap var mı? (İlk yönetici yalnızca hiç aktif ADMIN yokken oluşturulur.) */
    boolean existsByRoleAndActiveTrue(Role role);

    /** Kullanıcı adı alınmış mı? Çağıran, adı Account.normalizeUsername ile normalize etmiş olmalı. */
    boolean existsByUsername(String username);

    /** Girişte hesap araması. Çağıran, adı Account.normalizeUsername ile normalize etmiş olmalı. */
    java.util.Optional<Account> findByUsername(String username);
}