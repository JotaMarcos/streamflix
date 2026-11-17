package dev.streamflix.advisor;

import java.time.Duration;
import java.util.List;

/** Formato do JSON devolvido por GET /actuator/startup (apenas os campos usados). */
final class StartupData {

    private StartupData() {}

    record Response(Timeline timeline) {}

    record Timeline(List<Event> events) {}

    record Event(Duration duration, Step startupStep) {}

    record Step(Long id, Long parentId, String name, List<Tag> tags) {

        String tag(String key) {
            return tags == null ? null
                    : tags.stream().filter(t -> key.equals(t.key())).map(Tag::value).findFirst().orElse(null);
        }
    }

    record Tag(String key, String value) {}

    /**
     * Bean e o tempo PRÓPRIO gasto na sua criação: duração do evento menos a duração
     * dos beans filhos criados durante ele (dependências).
     */
    record BeanTiming(String beanName, String beanType, long millis) {}
}
