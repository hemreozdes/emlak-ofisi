package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Girişte hesabı kullanıcı adıyla bulur. common.security bu sınıfı TANIMAZ; Spring'in UserDetailsService
 * arayüzü üzerinden kullanılır (R5: common modüllere bağımlı olamaz, bağımlılık framework arayüzüyle tersine).
 */
@Service
class AccountUserDetailsService implements UserDetailsService {

    private final AccountRepository accounts;

    AccountUserDetailsService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    /**
     * Biçimi geçersiz kullanıcı adı da "bulunamadı" sayılır: yanıt ve süre "var olmayan kullanıcı" ile aynı kalır.
     * Mesajlar kullanıcı adını içermez (loga ve yanıta sızmasın).
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String normalized;
        try {
            normalized = Account.normalizeUsername(username);
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("Hesap bulunamadı.");
        }
        return accounts.findByUsername(normalized)
                .map(AccountPrincipal::from)
                .orElseThrow(() -> new UsernameNotFoundException("Hesap bulunamadı."));
    }
}