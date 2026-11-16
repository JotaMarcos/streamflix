package dev.streamflix.legacy;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PlaybackController.class)
class PlaybackControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    PlaybackService service;

    @Test
    void returnsManifest() throws Exception {
        given(service.manifestUrl("s1")).willReturn("https://cdn/s1.mpd");
        mvc.perform(get("/playback/s1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manifest").value("https://cdn/s1.mpd"));
    }
}
