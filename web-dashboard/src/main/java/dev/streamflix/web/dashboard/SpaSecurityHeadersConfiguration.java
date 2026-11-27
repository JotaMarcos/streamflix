package dev.streamflix.web.dashboard;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cabeçalhos de segurança da SPA. A política padrão do platform-starter ({@code default-src 'none'}) foi pensada para
 * APIs e bloquearia o JavaScript e o CSS que este módulo serve; aqui só a própria origem é liberada.
 *
 * <p>Referências: OWASP XSS Prevention Cheat Sheet (Trusted Types) e OWASP HTTP Headers Cheat Sheet (isolamento entre
 * origens e Permissions-Policy), categoria A02:2025 Security Misconfiguration.
 */
@Configuration
class SpaSecurityHeadersConfiguration implements WebMvcConfigurer {

    // base-uri fica em 'self' porque o Angular usa <base href="/">. Trusted Types impede que texto vire HTML ou
    // script pelas APIs perigosas do DOM; só as políticas do próprio Angular podem ser criadas.
    static final String SPA_POLICY = "default-src 'self'; img-src 'self' data:; object-src 'none'; "
            + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'; "
            + "require-trusted-types-for 'script'; trusted-types angular angular#bundler";

    // CORP em same-origin, mais estrito que o same-site sugerido pela OWASP: em localhost, same-site incluiria
    // qualquer outra porta da máquina.
    static final Map<String, String> ISOLATION_HEADERS = Map.of(
            "Cross-Origin-Opener-Policy", "same-origin",
            "Cross-Origin-Resource-Policy", "same-origin",
            "Cross-Origin-Embedder-Policy", "require-corp",
            "Permissions-Policy", "camera=(), geolocation=(), microphone=()");

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {

            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                // Roda depois do SecurityHeadersFilter, então substitui a CSP que ele definiu.
                response.setHeader("Content-Security-Policy", SPA_POLICY);
                ISOLATION_HEADERS.forEach(response::setHeader);
                return true;
            }
        });
    }
}
