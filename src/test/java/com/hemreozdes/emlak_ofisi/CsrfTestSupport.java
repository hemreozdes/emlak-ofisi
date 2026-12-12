package com.hemreozdes.emlak_ofisi;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * Testlerde CSRF: gerçek SPA akışının aynısı (XSRF-TOKEN cookie'si + X-XSRF-TOKEN başlığı, aynı değer).
 * Spring Security Test'in csrf() yardımcısı BİLEREK kullanılmaz (D-29): o yardımcı paylaşılan CsrfFilter'ın
 * token deposunu kalıcı olarak değiştirir ve önbellekteki bağlamı kullanan sonraki test sınıflarını bozar.
 */
public final class CsrfTestSupport {

    public static final String TOKEN = "test-csrf-token-1";

    private CsrfTestSupport() {
        // yalnızca statik metot
    }

    /** İsteğe geçerli CSRF çiftini ekler; isteğin mevcut cookie'leri (ör. SESSION) korunur. */
    public static RequestPostProcessor realCsrf() {
        return request -> {
            Cookie[] existing = request.getCookies() == null ? new Cookie[0] : request.getCookies();
            request.setCookies(Stream.concat(Arrays.stream(existing), Stream.of(new Cookie("XSRF-TOKEN", TOKEN)))
                    .toArray(Cookie[]::new));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}