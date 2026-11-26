package dev.streamflix.platform;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityHeadersFilterTest {

    private static final String API_CSP = "default-src 'none'; frame-ancestors 'none'";
    private static final String GRAPHIQL_CSP =
            "default-src 'none'; script-src 'unsafe-inline' https://esm.sh; "
                    + "style-src 'unsafe-inline' https://esm.sh; font-src data:; connect-src 'self'; "
                    + "worker-src https://esm.sh blob:; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

    @Test
    void appliesApiCspWhenGraphiqlDisabled() throws Exception {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/graphiql");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(API_CSP);
    }

    @Test
    void appliesApiCspForNonGraphiqlPath() throws Exception {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/graphql");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(API_CSP);
    }

    @Test
    void appliesGraphiqlCspForExactPath() throws Exception {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/graphiql");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(GRAPHIQL_CSP);
    }

    @Test
    void appliesApiCspForNearMissPath() throws Exception {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/graphiql2");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(API_CSP);
    }

    @Test
    void appliesApiCspForCaseInsensitivePath() throws Exception {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/GraphiQL");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(API_CSP);
    }

    @Test
    void handlesContextPath() throws Exception {
        var request = new MockHttpServletRequest();
        request.setContextPath("/api");
        request.setRequestURI("/api/graphiql");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(GRAPHIQL_CSP);
    }

    @Test
    void appliesApiCspWhenContextPathDoesNotMatch() throws Exception {
        var request = new MockHttpServletRequest();
        request.setContextPath("/api");
        request.setRequestURI("/graphiql");
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter("/graphiql").doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Content-Security-Policy")).isEqualTo(API_CSP);
    }

    @Test
    void graphiqlCspContainsNoUnsafeEval() {
        assertThat(GRAPHIQL_CSP).doesNotContain("'unsafe-eval'");
    }

    @Test
    void graphiqlCspContainsSelfConnect() {
        assertThat(GRAPHIQL_CSP).contains("connect-src 'self'");
    }

    @Test
    void graphiqlCspDeniesFrameAncestors() {
        assertThat(GRAPHIQL_CSP).contains("frame-ancestors 'none'");
    }

    @ParameterizedTest(name = "header [{0}]")
    @ValueSource(strings = {"X-Content-Type-Options", "X-Frame-Options", "Referrer-Policy",
            "Strict-Transport-Security", "Cache-Control"})
    void appliesAllSecurityHeaders(String header) throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(header)).isNotNull();
    }

    @Test
    void nosniffHeader() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    @Test
    void denyFrameOptions() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
    }

    @Test
    void noReferrerPolicy() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
    }

    @Test
    void hstsHeaderWithOneYear() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Strict-Transport-Security")).contains("max-age=31536000")
                .contains("includeSubDomains");
    }

    @Test
    void noStoreCache() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        new SecurityHeadersFilter().doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
    }
}
