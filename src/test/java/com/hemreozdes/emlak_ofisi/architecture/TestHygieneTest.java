package com.hemreozdes.emlak_ofisi.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test kodu hijyeni: üretim kurallarının (ArchitectureTest) test kaynaklarına uzanan karşılığı.
 * T1 (D-29): Spring Security Test'in csrf() yardımcısı yasak; paylaşılan CsrfFilter'ın token deposunu
 * kalıcı değiştirir ve önbellekteki bağlamı kullanan sonraki test sınıflarını sıraya bağlı olarak bozar.
 * Yerine: CsrfTestSupport.realCsrf() (gerçek cookie + başlık akışı).
 */
class TestHygieneTest {

    /** Yalnızca test kaynakları (target/test-classes), yalnızca ana paket. */
    private static final JavaClasses TEST_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.ONLY_INCLUDE_TESTS)
            .importPackages("com.hemreozdes.emlak_ofisi");

    static final ArchRule T1_NO_SPRING_CSRF_HELPER = noClasses()
            .should().callMethod(SecurityMockMvcRequestPostProcessors.class, "csrf")
            .because("D-29: csrf() paylaşılan CsrfFilter'ın deposunu kalıcı değiştirir; CsrfTestSupport.realCsrf() kullanın");

    @Test
    @DisplayName("T1: hiçbir test sınıfı Spring'in csrf() yardımcısını çağırmaz")
    void T1_csrfYardimcisiYasak() {
        T1_NO_SPRING_CSRF_HELPER.check(TEST_CLASSES);
    }

    @Test
    @DisplayName("T1 öz-test: içe aktarma boş değil (kural gerçekten test sınıflarını görüyor)")
    void T1_iceAktarmaBosDegil() {
        assertThat(TEST_CLASSES.contain("com.hemreozdes.emlak_ofisi.identity.LoginLogoutIntegrationTest")).isTrue();
        assertThat(TEST_CLASSES.contain("com.hemreozdes.emlak_ofisi.EmlakOfisiApplication"))
                .as("üretim sınıfları bu kuralın kapsamı dışında").isFalse();
    }

    @Test
    @DisplayName("T1 öz-test: kural bilerek yazılmış ihlali yakalar")
    void T1_ihlaliYakalar() {
        JavaClasses fixture = new ClassFileImporter().importPackages("com.hemreozdes.testhygienefixture");

        assertThat(T1_NO_SPRING_CSRF_HELPER.evaluate(fixture).hasViolation()).isTrue();
    }
}