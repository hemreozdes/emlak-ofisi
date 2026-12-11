package com.hemreozdes.emlak_ofisi.employee;

import jakarta.validation.Valid;

/**
 * employee modülünün diğer modüllere açılan TEK kapısı (Larman: Facade).
 * Okuma/yazma ayrımı (ISP), yalnızca okuyan ilk kullanıcı (followup, Sprint 3) gelince yapılacak (karar).
 * Doğrulama annotation'ları arayüzde: Bean Validation, uygulayan sınıfın yeni kısıt eklemesine izin vermez.
 */
public interface EmployeeFacade {

    /**
     * Yeni çalışan oluşturur.
     *
     * @throws com.hemreozdes.emlak_ofisi.common.error.DomainException EMPLOYEE_EMAIL_ALREADY_EXISTS
     * @throws jakarta.validation.ConstraintViolationException istek geçersizse (controller dışı çağıranlar için)
     */
    EmployeeDto create(@Valid CreateEmployeeRequest request);

    /**
     * @throws com.hemreozdes.emlak_ofisi.common.error.DomainException EMPLOYEE_NOT_FOUND
     */
    EmployeeDto getById(long id);

    /** Bu id'de aktif bir çalışan var mı? Hata fırlatmaz. */
    boolean existsActiveById(long id);
}