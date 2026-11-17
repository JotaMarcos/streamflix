package dev.streamflix.advisor;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.streamflix.advisor.StartupData.BeanTiming;
import dev.streamflix.advisor.StartupData.Event;
import dev.streamflix.advisor.StartupData.Response;
import dev.streamflix.advisor.StartupData.Step;
import dev.streamflix.advisor.StartupData.Tag;
import dev.streamflix.advisor.StartupData.Timeline;

class StartupCollectorTest {

    private static Event bean(long id, Long parent, String name, String type, long ms) {
        return new Event(Duration.ofMillis(ms), new Step(id, parent, "spring.beans.instantiate",
                List.of(new Tag("beanName", name), new Tag("beanType", type))));
    }

    @Test
    void keepsOnlyBeanEventsSortedBySlowest() {
        var response = new Response(new Timeline(List.of(
                bean(1, null, "fast", "class a.Fast", 5),
                new Event(Duration.ofMillis(900), new Step(2L, null, "spring.context.refresh", List.of())),
                bean(3, null, "slow", "class a.Slow", 1500),
                bean(4, null, "medium", "interface a.Medium", 80))));

        assertThat(StartupCollector.extract(response, 2)).extracting(BeanTiming::beanName)
                .containsExactly("slow", "medium");
    }

    @Test
    void subtractsChildBeansToFindTheRealCulprit() {
        // "service" levou 1600 ms, mas 1500 ms foram da dependência "cache" criada dentro dele.
        var response = new Response(new Timeline(List.of(
                bean(10, null, "service", "class a.Service", 1600),
                bean(11, 10L, "cache", "class a.Cache", 1500))));

        assertThat(StartupCollector.extract(response, 2)).containsExactly(
                new BeanTiming("cache", "a.Cache", 1500),
                new BeanTiming("service", "a.Service", 100));
    }

    @Test
    void handlesEmptyTimeline() {
        assertThat(StartupCollector.extract(new Response(null), 5)).isEmpty();
    }
}
