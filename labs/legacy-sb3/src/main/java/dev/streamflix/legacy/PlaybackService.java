package dev.streamflix.legacy;

import org.springframework.stereotype.Service;

@Service
public class PlaybackService {

    public String manifestUrl(String showId) {
        return "https://cdn.example/manifests/" + showId + ".mpd";
    }
}
