package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.common.error.DomainException;
import com.hemreozdes.emlak_ofisi.employee.EmployeeDto;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Oturumdaki hesabın GÜNCEL hâlini üretir. Oturumda yalnızca kimlikler var; durum, rol ve ad/soyad her çağrıda
 * veritabanından okunur (Information Expert: hesap durumu Account'ta, ad/soyad employee modülünde).
 */
@Service
@Transactional(readOnly = true)
class CurrentAccountService {

    private static final Logger log = LoggerFactory.getLogger(CurrentAccountService.class);

    private final AccountRepository accounts;
    private final EmployeeFacade employees;

    CurrentAccountService(AccountRepository accounts, EmployeeFacade employees) {
        this.accounts = accounts;
        this.employees = employees;
    }

    /**
     * @throws DomainException ACCOUNT_DISABLED (403): hesap girişten sonra pasife çekilmiş (karar A)
     */
    CurrentUserDto current(long accountId) {
        Account account = accounts.findById(accountId)
                // Hesaplar silinmez: oturumda olup tabloda olmayan hesap tutarsızlıktır → 500 (errorId ile)
                .orElseThrow(() -> new IllegalStateException("Oturumdaki hesap bulunamadı accountId=" + accountId));
        if (!account.isActive()) {
            log.info("Pasif hesapla istek reddedildi accountId={}", accountId);
            throw new DomainException(IdentityErrorCode.ACCOUNT_DISABLED, "Hesabınız pasif. Yöneticinizle görüşün.");
        }
        EmployeeDto employee = employees.getById(account.getEmployeeId());
        return new CurrentUserDto(account.getId(), account.getEmployeeId(), account.getUsername(),
                employee.firstName(), employee.lastName(), account.getRole().name());
    }
}