package dev.streamflix.web.dashboard;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

// O proxy do ng serve usa changeOrigin: o backend recebe o Host do :8083 com o Origin da porta do dev server.
// Sem CORS no dashboard, o pedido chega ao controller em qualquer porta, e a resposta não libera outras origens.
@SpringBootTest(properties = "management.server.port=-1")
class DevProxyRequestsTest {

    @Autowired
    private WebApplicationContext context;

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:4200", "http://localhost:4299", "http://localhost:61234"})
    void postsFromTheDevServerReachTheControllerOnAnyPort(String origin) throws Exception {
        var mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        // Subgrafo fora da lista de permissão: o 400 do controller prova que o pedido passou pela camada web.
        mockMvc.perform(post("/api/graphql/execute")
                        .header("Host", "localhost:8083")
                        .header("Origin", origin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"{ shows { id } }","subgraph":"ratings"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("catalog ou reviews")))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
