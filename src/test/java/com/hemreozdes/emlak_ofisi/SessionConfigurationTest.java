package com.hemreozdes.emlak_ofisi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * S1-4 K6: Oturum altyapısı uygulamanın gerçekten kurduğu hâliyle doğrulanır (gerçek PostgreSQL).
 * contextLoads ile aynı yapılandırma → bağlam önbellekten paylaşılır.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SessionConfigurationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SessionRepository<? extends Session> sessionRepository; // Spring Session'ın seçtiği depo

    @Test
    @DisplayName("S1-4 K6: oturum tabloları Flyway ile (V3) oluşturuldu")
    void S1_4_oturumTablolari_var() {
        Integer tables = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name IN ('spring_session', 'spring_session_attributes')
                """, Integer.class);
        assertThat(tables).isEqualTo(2);
    }

    @Test
    @DisplayName("S1-4 K6: oturumlar JDBC deposunda ve 2 saat işlem yapılmazsa sona erer")
    void S1_4_oturum_jdbcDeposundaVe2Saat() {
        Session session = sessionRepository.createSession();

        assertThat(sessionRepository.getClass().getSimpleName()).contains("Jdbc");    // bellek değil veritabanı
        assertThat(session.getMaxInactiveInterval()).isEqualTo(Duration.ofHours(2));
    }
}