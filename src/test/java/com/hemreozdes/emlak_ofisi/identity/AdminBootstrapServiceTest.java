package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * S1-3 kabul kriterleri: ilk yönetici adımı gerçek PostgreSQL ile test edilir. Her test sonunda geri alınır.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class AdminBootstrapServiceTest {

    private static final AdminSettings VALID = new AdminSettings(
            "Yonetici", "guclu-sifre-1", "Ayşe", "Yönetici", "ayse@ofis.com");

    @Autowired private AdminBootstrapService service;
    @Autowired private AccountRepository accounts;
    @Autowired private EmployeeFacade employees;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ApplicationContext context;

    @Test
    @DisplayName("S1-3 K1+K5+K6: yönetici yokken çalışan + ADMIN hesabı oluşur; şifre özetlenmiş saklanır")
    void S1_3_yoneticiYok_olusturulur() {
        assertThat(service.bootstrapIfNeeded(VALID)).isTrue();

        Account admin = accounts.findAll().getFirst();
        assertThat(admin.getUsername()).isEqualTo("yonetici");                      // küçük harfe çevrildi
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.getPasswordHash()).startsWith("{bcrypt}").isNotEqualTo("guclu-sifre-1");
        assertThat(passwordEncoder.matches("guclu-sifre-1", admin.getPasswordHash())).isTrue();
        assertThat(employees.getById(admin.getEmployeeId()).email()).isEqualTo("ayse@ofis.com"); // gerçek e-posta
    }

    @Test
    @DisplayName("S1-3 K2: ikinci çağrıda tekrar oluşturulmaz")
    void S1_3_ikinciCagri_tekrarOlusturmaz() {
        service.bootstrapIfNeeded(VALID);

        assertThat(service.bootstrapIfNeeded(VALID)).isFalse();
        assertThat(accounts.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("S1-3 K3: yönetici yokken eksik değişken → açılış durur, mesajda eksiklerin ADLARI var")
    void S1_3_eksikDegisken_adlariylaDurur() {
        AdminSettings missing = new AdminSettings("yonetici", null, "Ayşe", "Yönetici", " ");

        assertThatThrownBy(() -> service.bootstrapIfNeeded(missing))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD")
                .hasMessageContaining("ADMIN_EMAIL");
        assertThat(accounts.count()).isZero(); // hiçbir şey oluşturulmadı
    }

    @Test
    @DisplayName("S1-3 K4: yönetici varken değişkenler gerekmez")
    void S1_3_yoneticiVar_degiskenGerekmez() {
        service.bootstrapIfNeeded(VALID);
        AdminSettings empty = new AdminSettings(null, null, null, null, null);

        assertThat(service.bootstrapIfNeeded(empty)).isFalse(); // hata fırlatmaz
    }

    @Test
    @DisplayName("S1-3 K7: tırnaklı veya köşeli parantezli değer reddedilir; mesaj değeri içermez")
    void S1_3_tirnakliDeger_reddedilir() {
        AdminSettings wrapped = new AdminSettings("[yonetici]", "\"guclu-sifre-1\"", "Ayşe", "Yönetici", "ayse@ofis.com");

        assertThatThrownBy(() -> service.bootstrapIfNeeded(wrapped))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_USERNAME")
                .hasMessageContaining("ADMIN_PASSWORD")
                .message().doesNotContain("guclu-sifre-1");
        assertThat(accounts.count()).isZero();
    }

    @Test
    @DisplayName("S1-3 K5+K6: kurala uymayan kullanıcı adı veya kısa şifre reddedilir; mesaj değeri içermez")
    void S1_3_gecersizDeger_reddedilir() {
        assertThatThrownBy(() -> service.bootstrapIfNeeded(
                new AdminSettings("ali admin", "guclu-sifre-1", "Ayşe", "Yönetici", "ayse@ofis.com")))
                .isInstanceOf(IllegalStateException.class).message().doesNotContain("ali admin");
        assertThatThrownBy(() -> service.bootstrapIfNeeded(
                new AdminSettings("yonetici", "kisa", "Ayşe", "Yönetici", "ayse@ofis.com")))
                .isInstanceOf(IllegalStateException.class).message().doesNotContain("kisa");
        assertThat(accounts.count()).isZero();
    }

    @Test
    @DisplayName("S1-3 K8: logda yalnızca id'ler var; kullanıcı adı, şifre ve kişisel veri yok")
    void S1_3_log_hassasVeriIcermez(CapturedOutput output) {
        service.bootstrapIfNeeded(VALID);

        assertThat(output)
                .contains("İlk yönetici oluşturuldu accountId=")
                .doesNotContain("guclu-sifre-1")
                .doesNotContain("yonetici@")
                .doesNotContain("ayse@ofis.com")
                .doesNotContain("Ayşe");
        assertThat(VALID.toString()).isEqualTo("AdminSettings[gizlendi]");
    }

    @Test
    @DisplayName("S1-3 K9: açılış adımı testlerde kapalı (runner bean'i oluşturulmaz)")
    void S1_3_testlerdeAcilisAdimiKapali() {
        assertThat(context.getBeansOfType(AdminBootstrapRunner.class)).isEmpty();
    }
}