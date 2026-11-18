package dev.streamflix.catalog;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Correção revisada: a carga sai do construtor e roda em segundo plano após a subida. */
@Component
public class CatalogWarmupCache {

    private final Map<String, String> artwork = new ConcurrentHashMap<>();
    private final int items;

    public CatalogWarmupCache(@Value("${catalog.warmup.items:30}") int items) {
        this.items = items;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        Thread.ofVirtual().name("catalog-warmup").start(this::load);
    }

    void load() {
        for (int i = 0; i < items; i++) {
            try {
                Thread.sleep(50); // a chamada remota continua lenta, mas não bloqueia a subida
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            artwork.put("s" + i, "https://cdn.example/art/s" + i + ".jpg");
        }
    }

    /** Até o aquecimento terminar, devolve null: o chamador usa a imagem padrão. */
    public String artworkFor(String showId) {
        return artwork.get(showId);
    }
}
