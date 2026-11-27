package dev.streamflix.web.dashboard;

import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cache da SPA. O platform-starter manda {@code no-store} em toda resposta, o que obrigava o navegador a baixar de novo
 * todo o JavaScript a cada visita. Os arquivos com hash no nome mudam de nome a cada build e podem ficar em cache por
 * um ano; o index.html e as rotas da SPA são revalidados; a API continua sem cache.
 */
@Configuration
class StaticAssetCacheConfiguration implements WebMvcConfigurer {

    // Nomes gerados pelo build do Angular: main-ZJEOFFZ4.js, chunk-CoUl9bzC.js, styles-KXXOP32O.css.
    private static final Pattern HASHED_ASSET = Pattern.compile("^/[A-Za-z0-9_]+-[A-Za-z0-9]{8}\\.(?:js|css)$");

    static final String IMMUTABLE = "public, max-age=31536000, immutable";

    static final String REVALIDATE = "no-cache";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {

            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                var path = request.getRequestURI();
                if (HASHED_ASSET.matcher(path).matches()) {
                    response.setHeader("Cache-Control", IMMUTABLE);
                } else if (!path.startsWith("/api/") && !path.startsWith("/actuator")) {
                    response.setHeader("Cache-Control", REVALIDATE);
                }
                return true;
            }
        });
    }
}
