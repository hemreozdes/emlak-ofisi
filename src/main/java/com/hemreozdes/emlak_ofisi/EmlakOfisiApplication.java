package com.hemreozdes.emlak_ofisi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Uygulamanın giriş noktası.
 */
@SpringBootApplication
public class EmlakOfisiApplication {

	/**
	 * Veritabanı bağlantısı için zorunlu ortam değişkenleri. Eksikse Spring açılışın EN BAŞINDA durur ve
	 * eksik değişkenlerin adlarını yazar. Bu olmadan hata çok daha sonra, bağlantı havuzunda
	 * "'url' must start with jdbc" gibi nedenini söylemeyen bir mesajla çıkıyordu (S0-8 teşhis deneyimi).
	 */
	static final ApplicationContextInitializer<ConfigurableApplicationContext> REQUIRE_DATABASE_ENVIRONMENT =
			context -> context.getEnvironment().setRequiredProperties("DB_URL", "DB_USERNAME", "DB_PASSWORD");

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(EmlakOfisiApplication.class);
		application.addInitializers(REQUIRE_DATABASE_ENVIRONMENT); // kontrol, bağlam yenilenirken (refresh) ilk iş yapılır
		application.run(args);
	}
}