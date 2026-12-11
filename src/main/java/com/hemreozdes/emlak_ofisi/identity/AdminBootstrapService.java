package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.employee.CreateEmployeeRequest;
import com.hemreozdes.emlak_ofisi.employee.EmployeeDto;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * İlk yönetici oluşturma kuralı (S1-3).
 * GRASP - Controller (use-case): bootstrapAdmin sistem olayını karşılar; çalışan oluşturmayı employee
 * modülüne (EmployeeFacade, senkron arayüz; identity → employee izinli), hesap oluşturmayı Account'a devreder.
 * Tek transaction: hesap kaydı başarısız olursa çalışan kaydı da geri alınır (yarım "yönetici" kalmaz).
 */
@Service
class AdminBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    private final AccountRepository accounts;
    private final EmployeeFacade employees;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    AdminBootstrapService(AccountRepository accounts, EmployeeFacade employees,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.accounts = accounts;
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Hiç aktif ADMIN yoksa ayarlardan ilk yöneticiyi oluşturur; varsa hiçbir şey yapmaz (ayarlara bakmaz).
     * Public: @Transactional'ın proxy tarafından kesin uygulanması için.
     *
     * @return yönetici bu çağrıda oluşturulduysa true
     * @throws IllegalStateException ayarlar eksik veya geçersizse; mesaj DEĞİŞKEN ADLARINI içerir, değerleri değil
     */
    @Transactional
    public boolean bootstrapIfNeeded(AdminSettings settings) {
        if (accounts.existsByRoleAndActiveTrue(Role.ADMIN)) {
            log.debug("Aktif yönetici var; ilk yönetici adımı atlandı");
            return false;
        }
        String username = validate(settings);
        if (accounts.existsByUsername(username)) {
            throw new IllegalStateException(
                    "İlk yönetici oluşturulamadı: " + AdminSettings.USERNAME + " başka bir hesapta kullanılıyor.");
        }

        EmployeeDto employee = employees.create(new CreateEmployeeRequest(
                settings.firstName(), settings.lastName(), settings.email())); // aynı transaction'a katılır
        Account account = Account.create(employee.id(), username,
                passwordEncoder.encode(settings.password()), Role.ADMIN, clock.instant());
        accounts.saveAndFlush(account); // kısıt ihlali burada ortaya çıksın; transaction'ın tamamı geri alınsın

        log.info("İlk yönetici oluşturuldu accountId={} employeeId={}", account.getId(), employee.id()); // ad/şifre yok
        return true;
    }

    /** Ayarları sırayla doğrular; normalize edilmiş kullanıcı adını döner. */
    private static String validate(AdminSettings settings) {
        var missing = settings.missingVariables();
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "İlk yönetici oluşturulamadı: şu ortam değişkenleri eksik: " + missing);
        }
        var wrapped = settings.wrappedVariables();
        if (!wrapped.isEmpty()) {
            throw new IllegalStateException("İlk yönetici oluşturulamadı: şu değişkenler tırnak veya köşeli parantez "
                    + "içinde yazılmış: " + wrapped + ". Değerleri tırnaksız yazın.");
        }
        String username;
        try {
            username = Account.normalizeUsername(settings.username());
            PasswordPolicy.validate(settings.password());
        } catch (IllegalArgumentException e) {
            // Alt katmanların mesajları zaten değer içermez; hangi ayardan geldiğini belirtiyoruz
            throw new IllegalStateException("İlk yönetici oluşturulamadı (" + AdminSettings.USERNAME + "/"
                    + AdminSettings.PASSWORD + "): " + e.getMessage(), e);
        }
        return username;
    }
}