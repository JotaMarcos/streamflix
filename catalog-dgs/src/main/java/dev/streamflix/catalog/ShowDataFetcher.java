package dev.streamflix.catalog;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsEntityFetcher;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;

@DgsComponent
public class ShowDataFetcher {

    private final ShowRepository repository;

    public ShowDataFetcher(ShowRepository repository) {
        this.repository = repository;
    }

    @DgsQuery
    public List<Show> shows(@InputArgument String genre) {
        return repository.findAll(genre);
    }

    @DgsQuery
    public Show show(@InputArgument String id) {
        return repository.findById(id).orElse(null);
    }

    /** Chamado pelo gateway quando outro subgrafo precisa completar um Show. */
    @DgsEntityFetcher(name = "Show")
    public Show resolveShow(Map<String, Object> representation) {
        return repository.findById((String) representation.get("id")).orElse(null);
    }
}
