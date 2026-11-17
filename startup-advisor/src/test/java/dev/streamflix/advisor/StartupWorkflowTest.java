package dev.streamflix.advisor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import dev.streamflix.advisor.StartupData.BeanTiming;
import dev.streamflix.advisor.StartupWorkflow.Ranking;
import dev.streamflix.advisor.StartupWorkflow.SlowBean;

class StartupWorkflowTest {

    private final AdvisorProperties props = new AdvisorProperties(URI.create("http://localhost:18081"),
            null, List.of(Path.of("src")), 2, 1000, null);

    private final List<BeanTiming> measured = List.of(
            new BeanTiming("catalogWarmupCache", "dev.streamflix.catalog.CatalogWarmupCache", 1520),
            new BeanTiming("showRepository", "dev.streamflix.catalog.ShowRepository", 12));

    @Test
    void runsTheFourStepsInOrderAndInjectsSourceCode() throws Exception {
        var fake = new FakeChatModel(prompt -> prompt.contains("Escolha até")
                ? """
                  {"beans":[{"beanName":"catalogWarmupCache","beanType":"x","millis":1,
                  "hypothesis":"carga síncrona no construtor"}]}
                  """
                : "Use @Async ou carregue sob demanda.");
        var collector = mock(StartupCollector.class);
        given(collector.slowestBeans(15)).willReturn(measured);
        var sources = mock(SourceLocator.class);
        given(sources.find("dev.streamflix.catalog.CatalogWarmupCache")).willReturn(Optional.of("class CatalogWarmupCache {}"));

        var advices = new StartupWorkflow(ChatClient.builder(fake), collector, sources, props).run();

        assertThat(advices).singleElement().satisfies(a -> {
            assertThat(a.bean().millis()).isEqualTo(1520); // tempo medido, não o do LLM
            assertThat(a.bean().beanType()).isEqualTo("dev.streamflix.catalog.CatalogWarmupCache");
            assertThat(a.sourceFound()).isTrue();
            assertThat(a.recommendation()).contains("@Async");
        });
        assertThat(fake.prompts).hasSize(2);
        assertThat(fake.prompts.get(1)).contains("class CatalogWarmupCache {}").contains("<dados>");
    }

    @Test
    void discardsBeansInventedByTheModelAndDuplicates() {
        var ranking = new Ranking(List.of(
                new SlowBean("beanInexistente", "x.Y", 9999, "alucinação"),
                new SlowBean("showRepository", "x", 0, "ok"),
                new SlowBean("showRepository", "x", 0, "duplicado"),
                new SlowBean("catalogWarmupCache", "x", 0, "a".repeat(500))));

        List<SlowBean> result = StartupWorkflow.sanitize(ranking, measured, 2);

        assertThat(result).extracting(SlowBean::beanName).containsExactly("showRepository", "catalogWarmupCache");
        assertThat(result.get(1).hypothesis()).hasSize(300);
    }

    @Test
    void returnsEmptyWhenModelAnswersNothingUseful() {
        assertThat(StartupWorkflow.sanitize(null, measured, 3)).isEmpty();
        assertThat(StartupWorkflow.sanitize(new Ranking(null), measured, 3)).isEmpty();
    }
}
