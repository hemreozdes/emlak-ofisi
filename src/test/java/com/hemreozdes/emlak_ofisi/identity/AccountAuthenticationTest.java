package com.hemreozdes.emlak_ofisi.identity;

import com.hemreozdes.emlak_ofisi.TestcontainersConfiguration;
import com.hemreozdes.emlak_ofisi.employee.CreateEmployeeRequest;
import com.hemreozdes.emlak_ofisi.employee.EmployeeFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * S1-4 K2, K3, K4, K10: Şifre kontrolü gerçek hesap tablosu ve gerçek sağlayıcı yapılandırmasıyla.
 * ProviderManager, çalışma anındaki gibi doğrulamadan sonra kimlik bilgisini siler.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AccountAuthenticationTest {

    private static final String PASSWORD = "dogru-sifre-1";

    @Autowired private DaoAuthenticationProvider provider;
    @Autowired private AccountRepository accounts;
    @Autowired private EmployeeFacade employees;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private Clock clock;

    private AuthenticationManager manager;

    @BeforeEach
    void hesapOlustur() {
        manager = new ProviderManager(provider); // eraseCredentialsAfterAuthentication varsayılan: true
        long employeeId = employees.create(new CreateEmployeeRequest("Ali", "Yılmaz", "ali@ofis.com")).id();
        accounts.saveAndFlush(Account.create(employeeId, "ali", passwordEncoder.encode(PASSWORD), Role.ADMIN,
                clock.instant()));
    }

    private Authentication login(String username, String password) {
        return manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));
    }

    /**
     * Hesabı veritabanında pasife çeker. Ardından JPA önbelleğini temizler, çünkü gerçek bir istekte her giriş
     * yeni bir persistence context ile başlar (D-28). Sonunda değişikliğin gerçekten olduğunu doğrular, böylece
     * test yanlış sebeple yeşil kalamaz.
     */
    private void hesabiPasifYap() {
        jdbcTemplate.update("UPDATE account SET active = false WHERE username = 'ali'");
        entityManager.clear();
        assertThat(accounts.findByUsername("ali").orElseThrow().isActive()).isFalse();
    }

    @Test
    @DisplayName("S1-4 K1+K10: doğru bilgilerle giriş; rol yetkisi var, şifre özeti silinmiş")
    void S1_4_dogruBilgiler_girisYapar() {
        Authentication auth = login("ALI", PASSWORD); // kullanıcı adı büyük harfle de çalışır (normalize)

        assertThat(auth.isAuthenticated()).isTrue();
        AccountPrincipal principal = (AccountPrincipal) auth.getPrincipal();
        assertThat(principal.getUsername()).isEqualTo("ali");
        // Spring Security 7: şifreyle girişe FACTOR_PASSWORD faktör yetkisi de eklenir (D-27).
        // Bilinçli olarak tam liste doğrulanıyor: oturumda hangi yetkilerin olduğunu biz biliyoruz,
        // Spring bu davranışı değiştirirse test bunu yakalar.
        assertThat(auth.getAuthorities()).extracting(a -> a.getAuthority())
                .containsExactlyInAnyOrder("ROLE_ADMIN", "FACTOR_PASSWORD");
        assertThat(principal.getPassword()).isNull(); // K10: oturuma özet taşınmaz
        assertThat(auth.getCredentials()).isNull();   // ham şifre de silindi
    }

    @Test
    @DisplayName("S1-4 K2: yanlış şifre ve bilinmeyen kullanıcı birebir aynı hatayı verir")
    void S1_4_yanlisSifreVeBilinmeyenKullanici_ayniHata() {
        Throwable wrongPassword = org.junit.jupiter.api.Assertions.assertThrows(
                BadCredentialsException.class, () -> login("ali", "yanlis-sifre"));
        Throwable unknownUser = org.junit.jupiter.api.Assertions.assertThrows(
                BadCredentialsException.class, () -> login("olmayan", "yanlis-sifre"));

        assertThat(unknownUser.getClass()).isEqualTo(wrongPassword.getClass());
        assertThat(unknownUser.getMessage()).isEqualTo(wrongPassword.getMessage());
    }

    @Test
    @DisplayName("S1-4 K2: biçimi geçersiz kullanıcı adı da 'bilinmeyen kullanıcı' gibi davranır")
    void S1_4_gecersizBicim_bilinmeyenGibi() {
        assertThatThrownBy(() -> login("ali admin", PASSWORD)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("S1-4 K4: pasif hesap + doğru şifre → DisabledException")
    void S1_4_pasifHesap_dogruSifre_disabled() {
        hesabiPasifYap();
        assertThatThrownBy(() -> login("ali", PASSWORD)).isInstanceOf(DisabledException.class);
    }

    @Test
    @DisplayName("S1-4 K4: pasif hesap + YANLIŞ şifre → normal 'yanlış bilgi' hatası (hesap durumu sızmaz)")
    void S1_4_pasifHesap_yanlisSifre_durumSizmaz() {
        hesabiPasifYap();
        assertThatThrownBy(() -> login("ali", "yanlis-sifre")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("S1-4 K3: bilinmeyen kullanıcıda da şifre karşılaştırması yapılır (zamanlama koruması)")
    void S1_4_bilinmeyenKullanici_sifreKarsilastirmasiYapilir() {
        AtomicInteger comparisons = new AtomicInteger();
        PasswordEncoder real = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        PasswordEncoder counting = new PasswordEncoder() {      // gerçek özetleyiciyi sarar, karşılaştırmaları sayar
            @Override public String encode(CharSequence raw) { return real.encode(raw); }
            @Override public boolean matches(CharSequence raw, String encoded) {
                comparisons.incrementAndGet();
                return real.matches(raw, encoded);
            }
        };
        // Bizim yapılandırma metodumuz; kullanıcı servisi her zaman "bulunamadı" der
        DaoAuthenticationProvider configured = new IdentityConfig().authenticationProvider(
                username -> { throw new UsernameNotFoundException("yok"); }, counting);

        assertThatThrownBy(() -> new ProviderManager(configured)
                .authenticate(UsernamePasswordAuthenticationToken.unauthenticated("olmayan", "x")))
                .isInstanceOf(BadCredentialsException.class);
        assertThat(comparisons.get()).isPositive(); // kullanıcı yokken de karşılaştırma yapıldı → süre benzer
    }

    @Test
    @DisplayName("S1-4 K10: oturuma yazılan kimlik nesnesinde şifre özeti ve kullanıcı adı yok")
    void S1_4_serilestirilmisKimlik_ozetIcermez() throws Exception {
        AccountPrincipal principal = (AccountPrincipal) login("ali", PASSWORD).getPrincipal();
        String storedHash = accounts.findByUsername("ali").orElseThrow().getPasswordHash();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(principal); // Spring Session JDBC'nin yaptığı serileştirmenin aynısı
        }
        String serialized = bytes.toString(StandardCharsets.ISO_8859_1);
        assertThat(serialized).doesNotContain(storedHash).doesNotContain("{bcrypt}");
        assertThat(principal.toString()).doesNotContain("ali");
    }
}