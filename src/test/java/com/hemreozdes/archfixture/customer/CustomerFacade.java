package com.hemreozdes.archfixture.customer;

import com.hemreozdes.archfixture.followup.FollowupService;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * ÖZ-TEST FIXTURE'I: Bu dosyadaki sınıflar mimari kuralları BİLEREK ihlal eder.
 * Spring'in taradığı kök paketin (com.hemreozdes.emlak_ofisi) dışındadır; uygulamaya yüklenmez.
 */
public class CustomerFacade {
}

/** R1 + R2 ihlali: customer, followup'a bağımlı olamaz; followup → customer ile birlikte döngü oluşur. */
class CustomerUsesFollowup {
    FollowupService followup;
}

/** R4 için gerekli: Spring Data repository arayüzü. */
interface CustomerRepository extends Repository<CustomerFacade, Long> {
}

/** R4 ihlali: controller repository'ye doğrudan erişiyor. */
@RestController
class CustomerController {
    CustomerRepository repository;
}

/** R6 ihlali: parametresiz harf dönüşümü (Türkçe yerel ayarda hatalı). */
class LowercaseUser {
    String normalize(String value) {
        return value.toLowerCase();
    }
}

/** R9 olumlu kontrol: /api altında eşlenmiş controller ihlal SAYILMAMALI. */
@RestController
@RequestMapping("/api/customers")
class CompliantController {
}