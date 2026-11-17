package dev.streamflix.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CatalogWarmupCacheTest {

    @Test
    void loadsTheConfiguredNumberOfItems() throws Exception {
        var cache = new CatalogWarmupCache(2);
        assertThat(cache.artworkFor("s1")).endsWith("/s1.jpg");
        assertThat(cache.artworkFor("s2")).isNull();
    }
}
