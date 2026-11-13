package dev.streamflix.catalog;

import java.util.List;
import java.util.Map;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsEntityFetcher;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;

import dev.streamflix.platform.validation.InputRules;

@DgsComponent
public class ShowDataFetcher {

    private final ShowRepository repository;

    public ShowDataFetcher(ShowRepository repository) {
        this.repository = repository;
    }

    @DgsQuery
    public List<Show> shows(@InputArgument String genre) {
        return repository.findAll(InputRules.optionalText("genre", genre, 40));
    }

    @DgsQuery
    public Show show(@InputArgument String id) {
        return repository.findById(InputRules.requireShowId("id", id)).orElse(null);
    }

    /** Chamado pelo gateway quando outro subgrafo precisa completar um Show. */
    @DgsEntityFetcher(name = "Show")
    public Show resolveShow(Map<String, Object> representation) {
        String id = representation.get("id") instanceof String s ? s : null;
        return repository.findById(InputRules.requireShowId("id", id)).orElse(null);
    }
}
