package dev.streamflix.web.dashboard;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import dev.streamflix.platform.SecurityHeadersFilter;

// Arquivos de teste em src/test/resources/static: chunk-TESTE123.js imita um bundle com hash; sem-hash.js, não.
@SpringBootTest(properties = "management.server.port=-1")
class StaticAssetCacheConfigurationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    // Como em produção, o filtro do platform-starter (no-store em tudo) roda antes; a regra de cache tem de vencer.
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(new SecurityHeadersFilter()).build();
    }

    @Test
    void hashedBundlesStayCachedForAYear() throws Exception {
        mockMvc.perform(get("/chunk-TESTE123.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", StaticAssetCacheConfiguration.IMMUTABLE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/schemas", "/sem-hash.js"})
    void documentsAndUnhashedFilesAreRevalidated(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", StaticAssetCacheConfiguration.REVALIDATE));
    }

    @Test
    void apiResponsesAreNeverCached() throws Exception {
        mockMvc.perform(post("/api/graphql/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"{ shows { id } }","subgraph":"ratings"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Cache-Control", "no-store"));
    }
}
