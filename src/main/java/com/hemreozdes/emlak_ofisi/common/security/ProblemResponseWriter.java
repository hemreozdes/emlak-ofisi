package com.hemreozdes.emlak_ofisi.common.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Filtre seviyesinde (MVC'den önce) ProblemDetail yanıtı yazar.
 * ProblemDetail önce düz bir Map'e çevrilir: "code" gibi ek alanlar Jackson ayarlarından bağımsız
 * olarak üst seviyede çıkar; MVC katmanının ürettiği biçimle birebir aynı olur.
 */
@Component
class ProblemResponseWriter {

    private final JsonMapper jsonMapper; // Spring Boot'un yapılandırdığı Jackson 3 örneği

    ProblemResponseWriter(JsonMapper jsonMapper) { // R8: constructor enjeksiyonu
        this.jsonMapper = jsonMapper;
    }

    /** Durum kodunu, içerik türünü ve gövdeyi yazar. */
    void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name()); // Türkçe karakterler bozulmasın
        jsonMapper.writeValue(response.getOutputStream(), toFlatBody(problem));
    }

    /**
     * RFC 9457 alanları + ek alanlar (code vb.) aynı seviyede. LinkedHashMap: alan sırası sabit.
     * Boş (null) alanlar yazılmaz: Spring 7'de type varsayılan olarak null'dır ve RFC 9457'ye göre
     * "type" alanının yokluğu "about:blank" anlamına gelir. MVC katmanının çıktısıyla da tutarlı.
     */
    private static Map<String, Object> toFlatBody(ProblemDetail problem) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfPresent(body, "type", problem.getType());
        putIfPresent(body, "title", problem.getTitle());
        body.put("status", problem.getStatus());      // int: hiçbir zaman boş değil
        putIfPresent(body, "detail", problem.getDetail());
        putIfPresent(body, "instance", problem.getInstance());
        if (problem.getProperties() != null) {
            body.putAll(problem.getProperties());
        }
        return body;
    }

    /** Değer varsa metne çevirip ekler; null ise alanı hiç yazmaz (NullPointerException riski yok). */
    private static void putIfPresent(Map<String, Object> body, String key, Object value) {
        if (value != null) {
            body.put(key, value.toString());
        }
    }
}