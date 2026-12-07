package com.hemreozdes.emlak_ofisi;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * S0-8 kabul kriterleri 1–3: Veritabanı yapılandırması uygulamanın GERÇEKTEN kurduğu hâliyle doğrulanır.
 * contextLoads ile aynı yapılandırmayı kullanır; Spring bağlamı önbellekten paylaşılır (ek açılış süresi yok).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseConfigurationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ApplicationContext context;

    @Test
    @DisplayName("S0-8 K1: testler yerel geliştirme ve üretimle aynı PostgreSQL major sürümünde (18) koşar")
    void S0_8_postgresqlSurumu18() {
        // server_version_num: 180006 gibi bir sayı döner (18.6); ilk iki hane major sürümdür
        String versionNum = jdbcTemplate.queryForObject("SHOW server_version_num", String.class);
        assertThat(versionNum).startsWith("18");
    }

    @Test
    @DisplayName("S0-8 K2: Hibernate zamanı UTC saklar ve şemayı yalnızca doğrular")
    void S0_8_hibernate_utcVeValidate() {
        assertThat(entityManagerFactory.getProperties())
                .containsEntry("hibernate.jdbc.time_zone", "UTC")
                .containsEntry("hibernate.hbm2ddl.auto", "validate");
    }

    @Test
    @DisplayName("S0-8 K3: open-in-view kapalı (bağlantı istek boyunca tutulmaz)")
    void S0_8_openInView_kapali() {
        // Açık olsaydı Spring Boot bu interceptor'ı bean olarak kaydederdi
        assertThat(context.getBeansOfType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
    }
}