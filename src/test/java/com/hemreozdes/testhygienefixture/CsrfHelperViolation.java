package com.hemreozdes.testhygienefixture;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/**
 * ArchUnit öz-test fixture'ı: bilerek YASAK csrf() çağrısı içerir (D-29). Hiçbir zaman çalıştırılmaz;
 * yalnızca TestHygieneTest kuralın ihlali gerçekten yakaladığını kanıtlamak için okur.
 * Ana paketin (com.hemreozdes.emlak_ofisi) dışında: asıl kuralın taradığı sınıflara karışmaz.
 */
public class CsrfHelperViolation {

    Object violate() {
        return csrf();
    }
}