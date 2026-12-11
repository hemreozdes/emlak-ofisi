package com.hemreozdes.emlak_ofisi.employee;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Employee tablosuna erişim. Paket-özel: başka modüller veritabanına bu arayüz üzerinden bile erişemez
 * (yalnızca EmployeeFacade). Sorgular Spring Data'nın metot adlarından türetilir.
 */
interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /** E-posta zaten kayıtlı mı? Çağıran, e-postayı Employee.normalizeEmail ile normalize etmiş olmalı. */
    boolean existsByEmail(String email);

    /** Bu id'de aktif bir çalışan var mı? (Pasif çalışana hesap açılamaz kuralı için.) */
    boolean existsByIdAndActiveTrue(Long id);
}