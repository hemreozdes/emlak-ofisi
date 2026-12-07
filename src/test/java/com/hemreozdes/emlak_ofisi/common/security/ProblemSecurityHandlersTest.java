package com.hemreozdes.emlak_ofisi.common.security;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 401/403 handler'larının birim testleri. Spring bağlamı açılmaz; gerçek Jackson 3 ile yazılır.
 * Handler'ların güvenlik zincirine bağlandığı entegrasyon testi 3. adımda.
 */
class ProblemSecurityHandlersTest {

    private final ProblemResponseWriter writer = new ProblemResponseWriter(JsonMapper.builder().build());

    @Test
    @DisplayName("S0-5: 401 yanıtı düz code alanlı ProblemDetail'dir ve istisna mesajını sızdırmaz")
    void S0_5_girisYok_401ProblemDetailDoner() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/ornek");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ProblemAuthenticationEntryPoint(writer)
                .commence(request, response, new InsufficientAuthenticationException("GIZLI_AYRINTI"));

        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat((String) JsonPath.read(body, "$.code")).isEqualTo("AUTH_UNAUTHENTICATED"); // üst seviyede
        assertThat((String) JsonPath.read(body, "$.instance")).isEqualTo("/api/ornek");
        assertThat(body).doesNotContain("GIZLI_AYRINTI").doesNotContain("properties");
    }

    @Test
    @DisplayName("S0-5: 403 yanıtı düz code alanlı ProblemDetail'dir ve Türkçe karakterleri korur")
    void S0_5_yetkiYok_403ProblemDetailDoner() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/ornek/1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ProblemAccessDeniedHandler(writer)
                .handle(request, response, new AccessDeniedException("GIZLI_AYRINTI"));

        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat((String) JsonPath.read(body, "$.code")).isEqualTo("AUTH_ACCESS_DENIED");
        assertThat((String) JsonPath.read(body, "$.detail")).isEqualTo("Bu işlem için yetkiniz yok."); // ş, ç, ı bozulmadı
        assertThat(body).doesNotContain("GIZLI_AYRINTI");
    }
}