package com.hemreozdes.emlak_ofisi.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.springframework.web.bind.annotation.RequestMapping;
import java.util.Arrays;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/**
 * Mimari kuralların tek kaynağı (R1–R8).
 * Kök pakete göre parametrelidir: Aynı kurallar hem üretim koduna hem de bilerek kural ihlal eden
 * test fixture'ına uygulanır (öz-test). Böylece "kural boş paket üzerinde geçti ama aslında hiçbir
 * şey denetlemiyor" durumu yakalanır.
 */
final class ArchitectureRules {

    /**
     * Modül → bağımlı olabileceği modüller. Bütün modüller ayrıca "common"u kullanabilir.
     * PROJECT_STATE'teki bağımlılık listesinin TEK KAYNAĞI budur; değişiklik önce burada yapılır.
     */
    static final Map<String, Set<String>> ALLOWED_MODULE_DEPENDENCIES = Map.of(
            "employee", Set.of(),
            "identity", Set.of("employee"),
            "customer", Set.of(),
            "portfolio", Set.of(),
            "followup", Set.of("employee", "customer", "portfolio"),
            "meeting", Set.of("employee", "customer", "portfolio", "followup"));

    private final String root; // ör. "com.hemreozdes.emlak_ofisi"

    private ArchitectureRules(String root) {
        this.root = root;
    }

    /** Verilen kök paket için kural seti üretir. */
    static ArchitectureRules forRoot(String root) {
        return new ArchitectureRules(root);
    }

    /** R1 (yasak 1, 3, 4, 5): Her modül yalnızca izin haritasındaki modüllere bağımlı olabilir. */
    ArchRule r1ModuleDependencies() {
        List<ArchRule> rules = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : ALLOWED_MODULE_DEPENDENCIES.entrySet()) {
            String module = entry.getKey();
            String[] forbidden = ALLOWED_MODULE_DEPENDENCIES.keySet().stream()
                    .filter(other -> !other.equals(module) && !entry.getValue().contains(other))
                    .sorted()                      // hata mesajları her çalışmada aynı sırada çıksın
                    .map(this::modulePackage)
                    .toArray(String[]::new);
            rules.add(noClasses().that().resideInAPackage(modulePackage(module))
                    .should().dependOnClassesThat().resideInAnyPackage(forbidden)
                    .because(module + " yalnızca " + entry.getValue() + " ve common modüllerine bağımlı olabilir")
                    .allowEmptyShould(true)); // modül henüz boşken kırmızı olmasın; çalıştığını öz-test kanıtlar
        }
        return CompositeArchRule.of(rules).as("R1: modüller yalnızca izin verilen modüllere bağımlıdır");
    }

    /** R2: Modüller arasında döngüsel bağımlılık yok. */
    ArchRule r2NoCycles() {
        return slices().matching(root + ".(*)..").should().beFreeOfCycles()
                .allowEmptyShould(true)
                .as("R2: modüller arasında döngüsel bağımlılık yoktur");
    }

    /** R3 (yasak 2): JPA ilişkisi (@ManyToOne vb.) yalnızca aynı modüldeki türlere kurulabilir; modüller arası yalnızca ID. */
    ArchRule r3NoCrossModuleJpaRelations() {
        return fields().that().areAnnotatedWith(ManyToOne.class)
                .or().areAnnotatedWith(OneToMany.class)
                .or().areAnnotatedWith(OneToOne.class)
                .or().areAnnotatedWith(ManyToMany.class)
                .should(referenceOnlyTypesOfSameModule())
                .allowEmptyShould(true)
                .as("R3: modüller arası JPA ilişkisi yoktur");
    }

    /** R4 (yasak 6): Controller repository'ye doğrudan erişemez; arada servis katmanı olmalı. */
    ArchRule r4ControllersDoNotUseRepositories() {
        return noClasses().that().areAnnotatedWith(RestController.class)
                .should().dependOnClassesThat().areAssignableTo(Repository.class)
                .allowEmptyShould(true)
                .as("R4: controller repository'ye erişemez");
    }

    /** R5 (yasak 7): common hiçbir modüle bağımlı olamaz; böylece domain bilgisine de erişemez. */
    ArchRule r5CommonIsModuleIndependent() {
        String[] allModules = ALLOWED_MODULE_DEPENDENCIES.keySet().stream()
                .sorted().map(this::modulePackage).toArray(String[]::new);
        return noClasses().that().resideInAPackage(root + ".common..")
                .should().dependOnClassesThat().resideInAnyPackage(allModules)
                .allowEmptyShould(true)
                .as("R5: common hiçbir modüle bağımlı değildir");
    }

    /** R6 (D-03): Parametresiz harf dönüşümü yasak; Türkçe yerel ayarda "I" → "ı" olur. */
    ArchRule r6NoLocaleDependentCaseConversion() {
        return noClasses().should().callMethod(String.class, "toLowerCase")  // parametresiz sürüm
                .orShould().callMethod(String.class, "toUpperCase")
                .because("Türkçe yerel ayarda 'ADMIN'.toLowerCase() = 'admın' olur; Locale.ROOT kullanın")
                .as("R6: harf dönüşümü Locale.ROOT ile yapılır");
    }

    /** R7: "Şimdi" yalnızca enjekte edilen Clock'tan okunur; makinenin saatine/saat dilimine bağımlılık yok. */
    ArchRule r7TimeOnlyFromClock() {
        return noClasses().should().callMethod(Instant.class, "now")         // parametresiz now(); now(clock) serbest
                .orShould().callMethod(LocalDateTime.class, "now")
                .orShould().callMethod(LocalDate.class, "now")
                .orShould().callMethod(LocalTime.class, "now")
                .orShould().callMethod(ZonedDateTime.class, "now")
                .orShould().callMethod(OffsetDateTime.class, "now")
                .orShould().callMethod(System.class, "currentTimeMillis")
                .because("testte sabit saat verilebilmeli; Clock enjekte edin (bkz. TimeConfig)")
                .as("R7: zaman yalnızca Clock'tan okunur");
    }

    /** R8: Alan enjeksiyonu yasak; bağımlılıklar constructor'da görünür olmalı. */
    ArchRule r8NoFieldInjection() {
        return GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION
                .as("R8: yalnızca constructor enjeksiyonu kullanılır");
    }
    /**
     * R9: Veri dönen her REST controller sınıf seviyesinde /api altında eşlenir.
     * SecurityConfig "GET /**" isteklerini arayüz için açıyor; bu kural olmasaydı /api dışına yazılan
     * bir controller KORUMASIZ kalır ve veri sızardı (D-19).
     */
    ArchRule r9RestControllersUnderApi() {
        return classes().that().areAnnotatedWith(RestController.class)
                .should(beMappedUnderApi())
                .allowEmptyShould(true)
                .as("R9: REST controller'lar /api altında eşlenir");
    }

    // ---------------------------------------------------------------- yardımcılar

    /** "customer" → "com.hemreozdes.emlak_ofisi.customer.." (alt paketler dahil). */
    private String modulePackage(String module) {
        return root + "." + module + "..";
    }

    /** Sınıfın ait olduğu modül adı; kök paketin dışındaysa (java.util.List gibi) null. */
    private String moduleOf(JavaClass javaClass) {
        String packageName = javaClass.getPackageName();
        if (!packageName.startsWith(root + ".")) {
            return null;
        }
        String rest = packageName.substring(root.length() + 1);
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }

    /** R3'ün koşulu: Alanın türü ve generic parametreleri (List<Customer> → Customer) aynı modülde olmalı. */
    private ArchCondition<JavaField> referenceOnlyTypesOfSameModule() {
        return new ArchCondition<>("yalnızca aynı modüldeki türlere JPA ilişkisi kurmak") {
            @Override
            public void check(JavaField field, ConditionEvents events) {
                String ownerModule = moduleOf(field.getOwner());
                for (JavaClass target : field.getType().getAllInvolvedRawTypes()) {
                    String targetModule = moduleOf(target);
                    if (targetModule != null && !targetModule.equals(ownerModule)) {
                        events.add(SimpleConditionEvent.violated(field,
                                field.getFullName() + " başka modüldeki " + target.getName()
                                        + " türüne JPA ilişkisi kuruyor; yalnızca ID saklayın"));
                    }
                }
            }
        };
    }
    /** R9'un koşulu: Sınıfta @RequestMapping var ve bütün yolları /api ile başlıyor. */
    private static ArchCondition<JavaClass> beMappedUnderApi() {
        return new ArchCondition<>("sınıf seviyesinde /api ile başlayan @RequestMapping taşımak") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean underApi = javaClass.tryGetAnnotationOfType(RequestMapping.class)
                        // value ve path aynı anlamdadır; hangisi yazılmışsa o okunur
                        .map(mapping -> mapping.value().length > 0 ? mapping.value() : mapping.path())
                        .filter(paths -> paths.length > 0)
                        .map(paths -> Arrays.stream(paths)
                                .allMatch(path -> path.equals("/api") || path.startsWith("/api/")))
                        .orElse(false); // @RequestMapping hiç yoksa ihlal
                if (!underApi) {
                    events.add(SimpleConditionEvent.violated(javaClass, javaClass.getName()
                            + " sınıf seviyesinde /api altında @RequestMapping taşımıyor; uç korumasız kalabilir"));
                }
            }
        };
    }
}