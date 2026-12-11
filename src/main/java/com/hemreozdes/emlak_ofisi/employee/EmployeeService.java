package com.hemreozdes.emlak_ofisi.employee;

import com.hemreozdes.emlak_ofisi.common.error.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;

/**
 * EmployeeFacade'in uygulaması: çalışan kuralları ve transaction sınırı.
 * GRASP - Controller (use-case): Sistem olaylarını (createEmployee, getEmployee) karşılar, işi Employee'ye
 * (normalizasyon) ve repository'ye (kalıcılık) devreder.
 * Varsayılan transaction salt okunur; yazan metot ayrıca işaretlenir.
 */
@Service
@Validated                       // arayüzdeki @Valid'i devreye alır (controller dışı çağıranlar için)
@Transactional(readOnly = true)
class EmployeeService implements EmployeeFacade {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    /** V1'deki benzersizlik kısıtının adı: yalnızca bu ihlal 409'a çevrilir. */
    static final String EMAIL_UNIQUE_CONSTRAINT = "uk_employee_email";

    private final EmployeeRepository repository;
    private final Clock clock;

    EmployeeService(EmployeeRepository repository, Clock clock) { // R8: constructor enjeksiyonu
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public EmployeeDto create(CreateEmployeeRequest request) {
        // Çakışma kontrolü entity oluşturulup kaydedilmeden ÖNCE (Hibernate auto-flush tuzağı, eski projeden ders)
        if (repository.existsByEmail(Employee.normalizeEmail(request.email()))) {
            throw emailAlreadyExists();
        }
        Employee employee = Employee.create(
                request.firstName(), request.lastName(), request.email(), clock.instant()); // R7: zaman Clock'tan
        try {
            repository.saveAndFlush(employee); // flush: kısıt ihlali transaction sonunda değil, burada ortaya çıksın
        } catch (DataIntegrityViolationException e) {
            if (isViolationOf(e, EMAIL_UNIQUE_CONSTRAINT)) {
                throw emailAlreadyExists(); // eşzamanlı iki istek ön kontrolü birlikte geçtiyse
            }
            throw e; // başka bir kısıt: yanlış etiketlenmesin, olduğu gibi yükselsin (500 + errorId)
        }
        log.info("Çalışan oluşturuldu id={}", employee.getId()); // kişisel veri loglanmaz, yalnızca id
        return EmployeeMapper.toDto(employee);
    }

    @Override
    public EmployeeDto getById(long id) {
        return repository.findById(id)
                .map(EmployeeMapper::toDto)
                .orElseThrow(() -> new DomainException(EmployeeErrorCode.EMPLOYEE_NOT_FOUND,
                        "Çalışan bulunamadı: " + id));
    }

    @Override
    public boolean existsActiveById(long id) {
        return repository.existsByIdAndActiveTrue(id);
    }

    private static DomainException emailAlreadyExists() {
        // Mesajda e-posta yok: kişisel veri yanıta da loga da yazılmaz
        return new DomainException(EmployeeErrorCode.EMPLOYEE_EMAIL_ALREADY_EXISTS,
                "Bu e-posta adresiyle kayıtlı bir çalışan zaten var.");
    }

    /**
     * İstisna zincirinde, adı verilen veritabanı kısıtının ihlali var mı?
     * Hibernate kısıt adını getConstraintName() ile verir; zincirde yukarı doğru aranır.
     */
    static boolean isViolationOf(Throwable error, String constraintName) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation
                    && constraintName.equalsIgnoreCase(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}