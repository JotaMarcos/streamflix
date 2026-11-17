package dev.streamflix.advisor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Component;

import dev.streamflix.advisor.StartupWorkflow.Advice;

@Component
public class ReportWriter {

    public String render(List<Advice> advices) {
        var sb = new StringBuilder("# Relatório de inicialização\n\n");
        sb.append("> Recomendações geradas por LLM: revise como código de terceiros antes de aplicar.\n\n");
        if (advices.isEmpty()) {
            return sb.append("Nenhum bean lento encontrado.\n").toString();
        }
        for (Advice a : advices) {
            sb.append("## ").append(a.bean().beanName()).append(" (").append(a.bean().millis()).append(" ms)\n\n")
                    .append("- Classe: `").append(java.util.Objects.toString(a.bean().beanType(), "não informada pelo atuador"))
                    .append("`\n")
                    .append("- Fonte analisada: ").append(a.sourceFound() ? "sim" : "não").append("\n")
                    .append("- Hipótese: ").append(a.bean().hypothesis()).append("\n\n")
                    .append(a.recommendation()).append("\n\n");
        }
        return sb.toString();
    }

    public void write(Path file, String markdown) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, markdown, StandardCharsets.UTF_8);
    }
}
