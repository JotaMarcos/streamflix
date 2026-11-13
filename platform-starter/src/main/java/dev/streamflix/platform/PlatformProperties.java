package dev.streamflix.platform;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades da plataforma. Cada serviço declara apenas o time dono;
 * o restante vem pronto e seguro por padrão.
 */
@ConfigurationProperties("streamflix.platform")
public record PlatformProperties(String team, Boolean securityHeaders) {

    public PlatformProperties {
        team = (team == null || team.isBlank()) ? "unassigned" : team;
        securityHeaders = securityHeaders == null || securityHeaders;
    }
}
