package com.hemreozdes.emlak_ofisi.identity;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Uygulama açılışında ilk yönetici adımını tetikleyen ince katman. Hata fırlatırsa uygulama açılmaz
 * (onaylanan karar: eksik ADMIN_* ile açılış durur, DB_* kararıyla tutarlı).
 * Testlerde kapalıdır (src/test/resources/application.properties); servis testlerde doğrudan çağrılır.
 */
@Component
@ConditionalOnProperty(name = "emlak.bootstrap-admin.enabled", havingValue = "true", matchIfMissing = true)
class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminBootstrapService service;
    private final Environment environment;

    AdminBootstrapRunner(AdminBootstrapService service, Environment environment) {
        this.service = service;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        service.bootstrapIfNeeded(AdminSettings.from(environment));
    }
}