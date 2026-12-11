package com.hemreozdes.emlak_ofisi.employee;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Çalışan yönetimi HTTP ucu (Postman ile kullanılır; arayüz ekranı MVP dışı).
 * GRASP - Controller (UI): HTTP isteğini sistem olayına çevirir, işi facade'a devreder; iş kuralı içermez.
 * Sınıf paket-özel (A modeli); metotlar PUBLIC: @PreAuthorize'ın proxy tarafından kesin yakalanması için.
 */
@RestController
@RequestMapping("/api/employees")            // R9: veri dönen uç /api altında
@PreAuthorize("hasRole('ADMIN')")            // sınıftaki bütün metotlar yalnızca ADMIN
class EmployeeController {

    private final EmployeeFacade facade;     // servis değil arayüz: controller yalnızca sözleşmeyi bilir

    EmployeeController(EmployeeFacade facade) {
        this.facade = facade;
    }

    /** createEmployee: 201 + Location başlığı (oluşturulan kaynağın adresi) + çalışan. */
    @PostMapping
    public ResponseEntity<EmployeeDto> create(@Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeDto created = facade.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();   // /api/employees/{id}
        return ResponseEntity.created(location).body(created);
    }

    /** getEmployee: 200 veya 404 EMPLOYEE_NOT_FOUND (GlobalExceptionHandler çevirir). */
    @GetMapping("/{id}")
    public EmployeeDto get(@PathVariable long id) {
        return facade.getById(id);
    }
}