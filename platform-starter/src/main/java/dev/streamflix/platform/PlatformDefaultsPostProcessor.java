package dev.streamflix.platform;

import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Opiniões da plataforma aplicadas com a menor precedência:
 * o serviço pode sobrescrever qualquer valor no próprio application.yaml.
 */
public class PlatformDefaultsPostProcessor implements EnvironmentPostProcessor {

    static final Map<String, Object> DEFAULTS = Map.of(
            "spring.threads.virtual.enabled", "true",
            "management.endpoints.web.exposure.include", "health,info,metrics,startup",
            "management.endpoint.health.probes.enabled", "true",
            "server.shutdown", "graceful");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        environment.getPropertySources().addLast(new MapPropertySource("streamflixPlatformDefaults", DEFAULTS));
    }
}
