package com.hemreozdes.emlak_ofisi.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kuralların GERÇEKTEN ihlal yakaladığını kanıtlar.
 * Her kural, bilerek kural ihlal eden fixture'a uygulanır ve kırmızı olması beklenir.
 * Hata mesajında ihlal eden sınıfın adı aranır: Kural doğru sebeple kırılmalı, tesadüfen değil.
 */
class ArchitectureRulesSelfTest {

    private static final String FIXTURE_ROOT = "com.hemreozdes.archfixture";
    private static final String FIXTURE = FIXTURE_ROOT + ".";

    private static final JavaClasses FIXTURE_CLASSES = new ClassFileImporter().importPackages(FIXTURE_ROOT);
    private static final ArchitectureRules RULES = ArchitectureRules.forRoot(FIXTURE_ROOT);

    /** Kural kırmızı olmalı ve mesajda beklenen ihlal geçmeli. Mesaj, sonraki kontroller için döner. */
    private static String assertViolation(ArchRule rule, String expectedViolator) {
        AssertionError error = org.junit.jupiter.api.Assertions.assertThrows(
                AssertionError.class, () -> rule.check(FIXTURE_CLASSES));
        assertThat(error.getMessage()).contains(expectedViolator);
        return error.getMessage();
    }

    @Test
    @DisplayName("S0-4: fixture içe aktarıldı (boş küme üzerinde öz-test anlamsız olurdu)")
    void S0_4_fixture_iceAktarildi() {
        assertThat(FIXTURE_CLASSES.contain(FIXTURE + "customer.CustomerFacade")).isTrue();
        assertThat(FIXTURE_CLASSES.contain(FIXTURE + "followup.FollowupService")).isTrue();
    }

    @Test
    @DisplayName("S0-4 R1 öz-test: yasak bağımlılığı yakalar, izin verileni yakalamaz")
    void S0_4_R1_yasakBagimliligiYakalarIzinVerileniYakalamaz() {
        String message = assertViolation(RULES.r1ModuleDependencies(), "customer.CustomerUsesFollowup");
        // İzin verilen followup → customer bağımlılıkları ihlal SAYILMAMALI
        assertThat(message)
                .doesNotContain("FollowupService.customer")
                .doesNotContain("ActionEntity.customer");
    }

    @Test
    @DisplayName("S0-4 R2 öz-test: modüller arası döngüyü yakalar")
    void S0_4_R2_donguyuYakalar() {
        assertViolation(RULES.r2NoCycles(), "Cycle");
    }

    @Test
    @DisplayName("S0-4 R3 öz-test: modüller arası JPA ilişkisini yakalar")
    void S0_4_R3_modullerArasiJpaIliskisiniYakalar() {
        assertViolation(RULES.r3NoCrossModuleJpaRelations(), "ActionEntity.customer");
    }

    @Test
    @DisplayName("S0-4 R4 öz-test: repository kullanan controller'ı yakalar")
    void S0_4_R4_repositoryKullananControlleriYakalar() {
        assertViolation(RULES.r4ControllersDoNotUseRepositories(), "customer.CustomerController");
    }

    @Test
    @DisplayName("S0-4 R5 öz-test: modüle bağımlı common sınıfını yakalar")
    void S0_4_R5_moduleBagimliCommonuYakalar() {
        assertViolation(RULES.r5CommonIsModuleIndependent(), "common.CommonUsesCustomer");
    }

    @Test
    @DisplayName("S0-4 R6 öz-test: parametresiz toLowerCase çağrısını yakalar (D-03)")
    void S0_4_R6_parametresizHarfDonusumunuYakalar() {
        assertViolation(RULES.r6NoLocaleDependentCaseConversion(), "customer.LowercaseUser");
    }

    @Test
    @DisplayName("S0-4 R7 öz-test: Clock dışından okunan zamanı yakalar")
    void S0_4_R7_clockDisiZamaniYakalar() {
        assertViolation(RULES.r7TimeOnlyFromClock(), "followup.ClockViolator");
    }

    @Test
    @DisplayName("S0-4 R8 öz-test: alan enjeksiyonunu yakalar")
    void S0_4_R8_alanEnjeksiyonunuYakalar() {
        assertViolation(RULES.r8NoFieldInjection(), "followup.FieldInjected");
    }

    @Test
    @DisplayName("S0-6 R9 öz-test: /api dışındaki controller'ı yakalar, uyanı yakalamaz")
    void S0_6_R9_apiDisiControlleriYakalarUyaniYakalamaz() {
        String message = assertViolation(RULES.r9RestControllersUnderApi(), "customer.CustomerController");
        assertThat(message).doesNotContain("CompliantController"); // kural "her controller'ı reddeden" bir kural değil
    }
}