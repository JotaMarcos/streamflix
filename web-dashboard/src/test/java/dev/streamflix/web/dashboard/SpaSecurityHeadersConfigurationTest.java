package dev.streamflix.web.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import dev.streamflix.platform.SecurityHeadersFilter;

@SpringBootTest(properties = "management.server.port=-1")
class SpaSecurityHeadersConfigurationTest {

    @Autowired
    private WebApplicationContext context;

    // Como em produção, o filtro do platform-starter roda antes do DispatcherServlet; a política da SPA tem de vencer.
    @ParameterizedTest
    @ValueSource(strings = {"/", "/schemas", "/query-builder", "/history"})
    void spaRoutesForwardToIndexWithTheSpaPolicy(String path) throws Exception {
        var mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(new SecurityHeadersFilter()).build();

        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"))
                .andExpect(header().string("Content-Security-Policy", SpaSecurityHeadersConfiguration.SPA_POLICY));
    }

    @Test
    void spaPolicyOnlyTrustsTheOwnOrigin() {
        assertThat(SpaSecurityHeadersConfiguration.SPA_POLICY)
                .contains("default-src 'self'")
                .contains("object-src 'none'")
                .contains("frame-ancestors 'none'")
                .doesNotContain("unsafe-inline")
                .doesNotContain("unsafe-eval");
    }
}
