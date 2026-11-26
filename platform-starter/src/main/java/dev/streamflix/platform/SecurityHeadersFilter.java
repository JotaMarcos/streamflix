package dev.streamflix.platform;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Cabeçalhos de segurança aplicados a todas as respostas HTTP.
 * Aplica uma CSP específica para a página do GraphiQL quando habilitada (perfil dev)
 * e uma CSP restritiva para todas as outras respostas (padrão seguro).
 */
public class SecurityHeadersFilter extends OncePerRequestFilter {

    static final String API_POLICY = "default-src 'none'; frame-ancestors 'none'";
    static final String GRAPHIQL_POLICY =
            "default-src 'none'; script-src 'unsafe-inline' https://esm.sh; "
                    + "style-src 'unsafe-inline' https://esm.sh; font-src data:; connect-src 'self'; "
                    + "worker-src https://esm.sh blob:; frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

    private final String graphiqlPath;

    public SecurityHeadersFilter() {
        this(null);
    }

    public SecurityHeadersFilter(String graphiqlPath) {
        this.graphiqlPath = graphiqlPath;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        response.setHeader("Content-Security-Policy", isGraphiqlPage(request) ? GRAPHIQL_POLICY : API_POLICY);
        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }

    private boolean isGraphiqlPage(HttpServletRequest request) {
        if (graphiqlPath == null) {
            return false;
        }
        String requestPath = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (!requestPath.startsWith(contextPath)) {
            return false;
        }
        String pathWithoutContext = requestPath.substring(contextPath.length());
        return pathWithoutContext.equals(graphiqlPath);
    }
}
