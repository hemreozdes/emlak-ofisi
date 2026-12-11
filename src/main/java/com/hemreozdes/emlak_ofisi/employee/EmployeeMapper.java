package com.hemreozdes.emlak_ofisi.employee;

/**
 * Entity → DTO dönüşümü, elle yazılmış (kısıt: MapStruct yok). Paket-özel, durumsuz.
 * GRASP - Pure Fabrication: Dönüşüm ne Employee'nin ne de DTO'nun sorumluluğu; ayrı sınıf yüksek uyum sağlar.
 */
final class EmployeeMapper {

    private EmployeeMapper() {
        // yalnızca statik metot
    }

    static EmployeeDto toDto(Employee employee) {
        return new EmployeeDto(
                employee.getId(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getEmail(),
                employee.isActive(),
                employee.getCreatedAt());
    }
}