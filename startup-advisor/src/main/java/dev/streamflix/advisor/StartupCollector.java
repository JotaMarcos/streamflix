package dev.streamflix.advisor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import dev.streamflix.advisor.StartupData.BeanTiming;

/** Passo determinístico 1: coleta os dados de inicialização e ordena os beans pelo tempo. */
@Component
public class StartupCollector {

    private static final String BEAN_STEP = "spring.beans.instantiate";

    private final RestClient http;
    private final AdvisorProperties properties;

    public StartupCollector(RestClient.Builder builder, AdvisorProperties properties) {
        this.properties = properties;
        this.http = builder.baseUrl(TargetGuard.requireAllowed(properties.target(), properties.allowedHosts()).toString())
                .build();
    }

    public List<BeanTiming> slowestBeans(int limit) {
        // GET devolve uma cópia; POST esvaziaria o buffer de eventos do serviço analisado.
        StartupData.Response response = http.get().uri("/actuator/startup").retrieve().body(StartupData.Response.class);
        return extract(Objects.requireNonNull(response, "Resposta vazia do /actuator/startup"), limit);
    }

    static List<BeanTiming> extract(StartupData.Response response, int limit) {
        if (response.timeline() == null || response.timeline().events() == null) {
            return List.of();
        }
        var events = response.timeline().events().stream()
                .filter(e -> e.startupStep() != null && e.duration() != null).toList();
        // A duração de um bean inclui a criação das suas dependências: soma-se o tempo dos filhos
        // para obter o tempo próprio, que é o que de fato pode ser otimizado naquele bean.
        Map<Long, Long> childrenMillis = new HashMap<>();
        for (var e : events) {
            if (e.startupStep().parentId() != null && BEAN_STEP.equals(e.startupStep().name())) {
                childrenMillis.merge(e.startupStep().parentId(), e.duration().toMillis(), Long::sum);
            }
        }
        return events.stream()
                .filter(e -> BEAN_STEP.equals(e.startupStep().name()) && e.startupStep().tag("beanName") != null)
                .map(e -> new BeanTiming(e.startupStep().tag("beanName"), cleanType(e.startupStep().tag("beanType")),
                        e.duration().toMillis() - childrenMillis.getOrDefault(e.startupStep().id(), 0L)))
                .sorted(Comparator.comparingLong(BeanTiming::millis).reversed())
                .limit(limit)
                .toList();
    }

    /** O atuador publica o tipo como "class x.Y" ou "interface x.Y". */
    static String cleanType(String raw) {
        if (raw == null) {
            return null;
        }
        return raw.replaceFirst("^(class|interface|enum|record) ", "").strip();
    }
}
