package dev.streamflix.legacy;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlaybackController {

    private final PlaybackService service;
    private final ObjectMapper mapper;

    public PlaybackController(PlaybackService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping("/playback/{showId}")
    public Map<String, Object> playback(@PathVariable String showId) {
        return Map.of("showId", showId, "manifest", service.manifestUrl(showId));
    }

    @GetMapping("/playback/{showId}/raw")
    public String raw(@PathVariable String showId) throws Exception {
        return mapper.writeValueAsString(playback(showId));
    }
}
