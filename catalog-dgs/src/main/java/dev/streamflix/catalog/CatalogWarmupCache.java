package dev.streamflix.catalog;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Bean propositalmente lento: carrega "metadados" de forma síncrona no construtor.
 * Serve de alvo para o assistente de inicialização da Unidade 5.
 */
@Component
public class CatalogWarmupCache {

    private final Map<String, String> artwork = new HashMap<>();

    public CatalogWarmupCache(@Value("${catalog.warmup.items:30}") int items) throws InterruptedException {
        for (int i = 0; i < items; i++) {
            Thread.sleep(50); // simula uma chamada remota bloqueante por item
            artwork.put("s" + i, "https://cdn.example/art/s" + i + ".jpg");
        }
    }

    public String artworkFor(String showId) {
        return artwork.get(showId);
    }
}
