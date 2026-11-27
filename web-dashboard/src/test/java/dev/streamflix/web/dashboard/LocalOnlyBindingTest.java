package dev.streamflix.web.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

class LocalOnlyBindingTest {

    // OWASP A01:2025: sem autenticação, o padrão do dashboard é atender só a própria máquina. Lê o application.yml
    // direto para não depender de variáveis do ambiente de quem roda o teste.
    @Test
    void listensOnlyOnTheLoopbackInterfaceByDefault() throws IOException {
        var sources = new YamlPropertySourceLoader().load("application", new ClassPathResource("application.yml"));

        assertThat(String.valueOf(sources.get(0).getProperty("server.address"))).isEqualTo("127.0.0.1");
    }
}
