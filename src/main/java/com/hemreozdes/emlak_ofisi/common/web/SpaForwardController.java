package com.hemreozdes.emlak_ofisi.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * React'in tarayıcıda yönettiği adresleri (/aksiyonlar, /musteriler/42) index.html'e yönlendirir.
 * Kullanıcı bu adreslerden birinde sayfayı yenilediğinde sunucu 404 yerine arayüzü döner; React adresi okuyup
 * doğru ekranı açar. Yalnızca statik index.html döner; VERİ DÖNMEZ (veri her zaman korumalı /api üzerinden gelir).
 *
 * @Controller (RestController değil): Gövde yazmaz, isteği dosyaya yönlendirir. R9 kapsamı dışındadır.
 */
@Controller
class SpaForwardController {

    /**
     * İlk adres parçası: ayrılmış önekler (api, actuator, assets, error) DEĞİL ve nokta içermiyor.
     * Nokta kuralı: /favicon.svg gibi dosya istekleri yönlendirilmez, gerçek dosya ya da 404 döner.
     */
    private static final String APP_SEGMENT = "{segment:(?!(?:api|actuator|assets|error)$)[^.]+}";

    @GetMapping({"/" + APP_SEGMENT, "/" + APP_SEGMENT + "/**"}) // /aksiyonlar ve /musteriler/42
    String forwardToIndex() {
        return "forward:/index.html"; // sunucu içi yönlendirme: tarayıcıdaki adres değişmez
    }
}