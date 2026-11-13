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

    static final Map<String, Object> DEFAULTS = Map.ofEntries(
            Map.entry("spring.threads.virtual.enabled", "true"),
            Map.entry("server.shutdown", "graceful"),
            // Atuador: só na interface local; cada serviço define management.server.port.
            Map.entry("management.server.address", "127.0.0.1"),
            Map.entry("management.endpoints.web.exposure.include", "health,info,metrics,startup"),
            Map.entry("management.endpoint.health.probes.enabled", "true"),
            Map.entry("management.endpoint.health.show-details", "never"),
            // Erros sem rastro de pilha nem mensagem interna (OWASP A05).
            Map.entry("server.error.include-stacktrace", "never"),
            Map.entry("server.error.include-message", "never"),
            // Ferramentas de exploração desligadas por padrão; o perfil dev as religa.
            // O DGS controla a introspecção: não definir também spring.graphql.schema.introspection.
            Map.entry("dgs.graphql.graphiql.enabled", "false"),
            Map.entry("dgs.graphql.introspection.enabled", "false"),
            Map.entry("spring.grpc.server.reflection.enabled", "false"));

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        environment.getPropertySources().addLast(new MapPropertySource("streamflixPlatformDefaults", DEFAULTS));
    }
}
