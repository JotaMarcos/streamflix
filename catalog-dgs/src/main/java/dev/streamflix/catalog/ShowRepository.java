package dev.streamflix.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

@Repository
public class ShowRepository {

    private final List<Show> shows = List.of(
            new Show("s1", "Código Amazônia", "Drama", 2026),
            new Show("s2", "Latência Zero", "Ficção científica", 2025),
            new Show("s3", "O Último Deploy", "Comédia", 2024),
            new Show("s4", "Threads Virtuais", "Documentário", 2026));

    public List<Show> findAll(String genre) {
        return genre == null ? shows
                : shows.stream().filter(s -> s.genre().equalsIgnoreCase(genre)).toList();
    }

    public Optional<Show> findById(String id) {
        return shows.stream().filter(s -> s.id().equals(id)).findFirst();
    }
}
