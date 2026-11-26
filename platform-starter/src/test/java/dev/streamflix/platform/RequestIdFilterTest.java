package dev.streamflix.platform;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    @ParameterizedTest(name = "preserva id válido [{0}]")
    @ValueSource(strings = {"abcdefgh", "eae30a9f-77ba-4918-890a-47955ebac147"})
    void keepsValidIds(String id) {
        assertThat(RequestIdFilter.sanitize(id)).isEqualTo(id);
    }

    @ParameterizedTest(name = "substitui id inválido [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"abc1234", "x\r\nSet-Cookie: s=1", "<img src=x>"})
    void replacesInvalidIds(String id) {
        String result = RequestIdFilter.sanitize(id);
        assertThat(result).isNotEqualTo(id).matches(RequestIdFilter.VALID_ID);
    }

    @Test
    void rejectsIdOneAboveMaxLength() {
        assertThat(RequestIdFilter.sanitize("a".repeat(65))).hasSize(36);
        assertThat(RequestIdFilter.sanitize("a".repeat(64))).hasSize(64);
    }

    @Test
    void echoesIdInResponseHeaderAndAddsSecurityHeaders() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER, "client-0001");
        var response = new MockHttpServletResponse();

        new RequestIdFilter().doFilter(request, response, new MockFilterChain());
        new SecurityHeadersFilter(null).doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo("client-0001");
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeader("Content-Security-Policy")).contains("default-src 'none'");
    }
}
