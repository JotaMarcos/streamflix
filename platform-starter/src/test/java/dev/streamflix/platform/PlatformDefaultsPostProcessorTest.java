package dev.streamflix.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class PlatformDefaultsPostProcessorTest {

    @Test
    void appliesDefaultsWithLowestPrecedenceSoServicesCanOverride() {
        var env = new StandardEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("service",
                Map.of("dgs.graphql.graphiql.enabled", "true")));

        new PlatformDefaultsPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.threads.virtual.enabled")).isEqualTo("true");
        assertThat(env.getProperty("dgs.graphql.graphiql.enabled")).isEqualTo("true"); // o serviço venceu
        assertThat(env.getPropertySources().stream().reduce((a, b) -> b).orElseThrow().getName())
                .isEqualTo("streamflixPlatformDefaults");
    }
}
