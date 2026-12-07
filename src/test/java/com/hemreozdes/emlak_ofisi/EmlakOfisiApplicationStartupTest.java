package com.hemreozdes.emlak_ofisi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.MissingRequiredPropertiesException;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * S0-8 K5: Zorunlu ortam değişkeni kontrolü. Uygulama ve veritabanı açılmaz; yalnızca kontrolün kendisi test edilir.
 * Not: .env dosyası burada okunmaz (o, Spring Boot'un yapılandırma yüklemesinin işi); test bu yüzden yerelde ve CI'da aynı sonucu verir.
 */
class EmlakOfisiApplicationStartupTest {

	@Test
	@DisplayName("S0-8 K5: değişkenler eksikse açılış, eksik değişkenlerin adlarıyla durur")
	void S0_8_eksikDegisken_adlariylaDurur() {
		try (GenericApplicationContext context = new GenericApplicationContext()) {
			EmlakOfisiApplication.REQUIRE_DATABASE_ENVIRONMENT.initialize(context);

			assertThatThrownBy(() -> context.getEnvironment().validateRequiredProperties())
					.isInstanceOf(MissingRequiredPropertiesException.class)
					.hasMessageContaining("DB_URL")
					.hasMessageContaining("DB_USERNAME")
					.hasMessageContaining("DB_PASSWORD");
		}
	}

	@Test
	@DisplayName("S0-8 K5 (kontrol): değişkenler varsa açılış durmaz")
	void S0_8_degiskenlerVar_aciliDurmaz() {
		try (GenericApplicationContext context = new GenericApplicationContext()) {
			context.setEnvironment(new MockEnvironment()
					.withProperty("DB_URL", "jdbc:postgresql://localhost:5432/test")
					.withProperty("DB_USERNAME", "test")
					.withProperty("DB_PASSWORD", "test"));
			EmlakOfisiApplication.REQUIRE_DATABASE_ENVIRONMENT.initialize(context);

			assertThatCode(() -> context.getEnvironment().validateRequiredProperties()).doesNotThrowAnyException();
		}
	}
}