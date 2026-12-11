package com.hemreozdes.emlak_ofisi.employee;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.hemreozdes.emlak_ofisi.common.error.DomainException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * EmployeeFacade sözleşmesinin entegrasyon testleri (gerçek PostgreSQL, Testcontainers).
 * @Transactional: her test sonunda geri alınır; testler birbirinin verisini görmez.
 * Spring bağlamı contextLoads ile aynı → önbellekten paylaşılır, yeni container açılmaz.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class EmployeeServiceTest {

    @Autowired
    private EmployeeFacade facade;   // modül dışından nasıl görünüyorsa öyle test edilir

    @Test
    @DisplayName("S1-2 K1+K2: çalışan oluşturulur, id atanır, e-posta normalize edilir")
    void S1_2_create_kaydederVeNormalizeEder() {
        EmployeeDto created = facade.create(new CreateEmployeeRequest(" Ali ", "Yılmaz", "Ali@Ofis.COM"));

        assertThat(created.id()).isPositive();
        assertThat(created.firstName()).isEqualTo("Ali");
        assertThat(created.email()).isEqualTo("ali@ofis.com");
        assertThat(created.active()).isTrue();
        assertThat(created.createdAt()).isNotNull();
        assertThat(facade.getById(created.id()).email()).isEqualTo("ali@ofis.com"); // gerçekten kaydedildi
    }

    @Test
    @DisplayName("S1-2 K3: aynı e-posta büyük/küçük harf farkıyla bile reddedilir (409)")
    void S1_2_ayniEposta_buyukKucukHarfFarkliylaBile_reddedilir() {
        facade.create(new CreateEmployeeRequest("Ali", "Yılmaz", "ali@ofis.com"));

        assertThatThrownBy(() -> facade.create(new CreateEmployeeRequest("Veli", "Kaya", "ALI@OFIS.com")))
                .isInstanceOf(DomainException.class)
                .satisfies(e -> assertThat(((DomainException) e).errorCode())
                        .isEqualTo(EmployeeErrorCode.EMPLOYEE_EMAIL_ALREADY_EXISTS));
    }

    @Test
    @DisplayName("S1-2 K5: olmayan çalışan EMPLOYEE_NOT_FOUND fırlatır")
    void S1_2_olmayanCalisan_bulunamadi() {
        assertThatThrownBy(() -> facade.getById(999_999L))
                .isInstanceOf(DomainException.class)
                .satisfies(e -> assertThat(((DomainException) e).errorCode())
                        .isEqualTo(EmployeeErrorCode.EMPLOYEE_NOT_FOUND));
    }

    @Test
    @DisplayName("S1-2 K7: existsActiveById aktif çalışan için true, olmayan için false")
    void S1_2_existsActiveById() {
        long id = facade.create(new CreateEmployeeRequest("Ali", "Yılmaz", "ali@ofis.com")).id();

        assertThat(facade.existsActiveById(id)).isTrue();
        assertThat(facade.existsActiveById(999_999L)).isFalse();
    }

    @Test
    @DisplayName("S1-2: facade, controller dışından gelen geçersiz isteği veritabanına ulaşmadan reddeder")
    void S1_2_gecersizIstek_facadeSeviyesindeReddedilir() {
        assertThatThrownBy(() -> facade.create(new CreateEmployeeRequest("Ali", "Yılmaz", "e-posta-degil")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> facade.create(new CreateEmployeeRequest("A".repeat(101), "Yılmaz", "a@b.com")))
                .isInstanceOf(ConstraintViolationException.class); // 100 sınırı (V1 ile aynı)
    }

    @Test
    @DisplayName("S1-2 K8: oluşturma logunda ad, soyad ve e-posta yok, yalnızca id")
    void S1_2_log_kisiselVeriIcermez(CapturedOutput output) {
        long id = facade.create(new CreateEmployeeRequest("Gizliad", "Gizlisoyad", "gizli@ofis.com")).id();

        assertThat(output)
                .contains("Çalışan oluşturuldu id=" + id)
                .doesNotContain("Gizliad")
                .doesNotContain("Gizlisoyad")
                .doesNotContain("gizli@ofis.com");
    }

    @Test
    @DisplayName("S1-2: yalnızca e-posta kısıtı 409'a çevrilir, başka kısıt ihlali yanlış etiketlenmez")
    void S1_2_kisitTanima_yalnizcaEpostaKisiti() {
        DataIntegrityViolationException emailViolation = new DataIntegrityViolationException("x",
                new org.hibernate.exception.ConstraintViolationException("x", new SQLException(), "uk_employee_email"));
        DataIntegrityViolationException otherViolation = new DataIntegrityViolationException("x",
                new org.hibernate.exception.ConstraintViolationException("x", new SQLException(), "employee_first_name_check"));

        assertThat(EmployeeService.isViolationOf(emailViolation, EmployeeService.EMAIL_UNIQUE_CONSTRAINT)).isTrue();
        assertThat(EmployeeService.isViolationOf(otherViolation, EmployeeService.EMAIL_UNIQUE_CONSTRAINT)).isFalse();
    }
}