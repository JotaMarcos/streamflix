package dev.streamflix.web.dashboard;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CSP da SPA. A política padrão do platform-starter ({@code default-src 'none'}) foi pensada para APIs e bloquearia
 * o JavaScript e o CSS que este módulo serve; aqui só a própria origem é liberada.
 */
@Configuration
class SpaSecurityHeadersConfiguration implements WebMvcConfigurer {

    static final String SPA_POLICY = "default-src 'self'; img-src 'self' data:; object-src 'none'; "
            + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {

            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                // Roda depois do SecurityHeadersFilter, então substitui a CSP que ele definiu.
                response.setHeader("Content-Security-Policy", SPA_POLICY);
                return true;
            }
        });
    }
}
