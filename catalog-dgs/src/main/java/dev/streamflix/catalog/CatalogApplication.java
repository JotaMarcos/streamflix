package dev.streamflix.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;

@SpringBootApplication
public class CatalogApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(CatalogApplication.class);
        // Registra cada etapa da inicialização para o endpoint /actuator/startup (Unidade 5).
        app.setApplicationStartup(new BufferingApplicationStartup(4096));
        app.run(args);
    }
}
