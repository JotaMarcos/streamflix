package dev.streamflix.advisor;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do assistente. Validada na inicialização: valores fora da regra
 * impedem a aplicação de subir (falhar cedo é mais barato que falhar em produção).
 */
@ConfigurationProperties("advisor")
public record AdvisorProperties(URI target, List<String> allowedHosts, List<Path> sourceRoots,
        int topBeans, int maxSourceChars, Path report) {

    public AdvisorProperties {
        if (target == null) {
            throw new IllegalArgumentException("advisor.target é obrigatório.");
        }
        allowedHosts = allowedHosts == null || allowedHosts.isEmpty() ? List.of("localhost", "127.0.0.1") : allowedHosts;
        sourceRoots = sourceRoots == null ? List.of() : sourceRoots;
        if (topBeans < 1 || topBeans > 10) {
            throw new IllegalArgumentException("advisor.top-beans deve estar entre 1 e 10.");
        }
        if (maxSourceChars < 500 || maxSourceChars > 20_000) {
            throw new IllegalArgumentException("advisor.max-source-chars deve estar entre 500 e 20000.");
        }
        report = report == null ? Path.of("build/startup-report.md") : report;
    }
}
