package com.hemreozdes.emlak_ofisi.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mimari kuralları ÜRETİM koduna uygular. Test sınıfları ve fixture içe aktarılmaz.
 * Her kural ayrı bir test: hangi kuralın kırıldığı test adından okunur.
 */
class ArchitectureTest {

    private static final String ROOT = "com.hemreozdes.emlak_ofisi";

    // Sınıflar bir kez içe aktarılır (yavaş işlem); bütün testler aynı kümeyi kullanır
    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);

    private static final ArchitectureRules RULES = ArchitectureRules.forRoot(ROOT);

    @Test
    @DisplayName("S0-4: içe aktarılan küme yalnızca üretim kodudur (fixture ve testler dahil değil)")
    void S0_4_iceAktarma_yalnizcaUretimKodu() {
        // Bu test olmadan, içe aktarma yanlış yapılandırılırsa kurallar boş küme üzerinde "geçerdi"
        assertThat(PRODUCTION_CLASSES.contain(ROOT + ".EmlakOfisiApplication")).isTrue();
        assertThat(PRODUCTION_CLASSES.stream().map(c -> c.getPackageName()))
                .noneMatch(pkg -> pkg.contains("archfixture") || pkg.contains("architecture"));
    }

    @Test
    @DisplayName("S0-4 R1: modüller yalnızca izin verilen modüllere bağımlıdır")
    void S0_4_R1_modulBagimliliklari() {
        RULES.r1ModuleDependencies().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R2: modüller arasında döngü yoktur")
    void S0_4_R2_donguYok() {
        RULES.r2NoCycles().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R3: modüller arası JPA ilişkisi yoktur")
    void S0_4_R3_modullerArasiJpaIliskisiYok() {
        RULES.r3NoCrossModuleJpaRelations().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R4: controller repository'ye erişemez")
    void S0_4_R4_controllerRepositoryKullanmaz() {
        RULES.r4ControllersDoNotUseRepositories().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R5: common hiçbir modüle bağımlı değildir")
    void S0_4_R5_commonModulBagimsiz() {
        RULES.r5CommonIsModuleIndependent().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R6: harf dönüşümü Locale.ROOT ile yapılır (D-03)")
    void S0_4_R6_yerelAyardanBagimsizHarfDonusumu() {
        RULES.r6NoLocaleDependentCaseConversion().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R7: zaman yalnızca Clock'tan okunur")
    void S0_4_R7_zamanYalnizcaClocktan() {
        RULES.r7TimeOnlyFromClock().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-4 R8: yalnızca constructor enjeksiyonu kullanılır")
    void S0_4_R8_alanEnjeksiyonuYok() {
        RULES.r8NoFieldInjection().check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("S0-6 R9: REST controller'lar /api altında eşlenir")
    void S0_6_R9_restControllerlarApiAltinda() {
        RULES.r9RestControllersUnderApi().check(PRODUCTION_CLASSES);
    }
}