package dev.streamflix.advisor;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * Proteção contra SSRF (OWASP A10): o assistente só consulta hosts de uma lista de permissão,
 * por HTTP ou HTTPS, sem credenciais embutidas na URL.
 */
public final class TargetGuard {

    private TargetGuard() {}

    public static URI requireAllowed(URI target, List<String> allowedHosts) {
        String scheme = target.getScheme() == null ? "" : target.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IllegalArgumentException("Esquema não permitido: use http ou https.");
        }
        if (target.getUserInfo() != null) {
            throw new IllegalArgumentException("Credenciais na URL não são permitidas.");
        }
        String host = target.getHost() == null ? "" : target.getHost().toLowerCase(Locale.ROOT);
        if (!allowedHosts.contains(host)) {
            throw new IllegalArgumentException("Host fora da lista de permissão: " + host);
        }
        return target;
    }
}
