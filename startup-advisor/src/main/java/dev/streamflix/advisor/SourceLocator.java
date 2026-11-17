package dev.streamflix.advisor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

/**
 * Passo determinístico 3: localiza o código-fonte de uma classe nas raízes configuradas.
 * O nome da classe vem de dados externos; por isso é validado e o caminho é confinado
 * à raiz (proteção contra path traversal, OWASP A01).
 */
@Component
public class SourceLocator {

    static final Pattern FQCN = Pattern.compile("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)*");
    static final Pattern BEAN_NAME = Pattern.compile("[A-Za-z_][\\w]{0,100}");
    private static final int MAX_DEPTH = 12;

    private final AdvisorProperties properties;

    public SourceLocator(AdvisorProperties properties) {
        this.properties = properties;
    }

    public Optional<String> find(String beanType) {
        if (beanType == null) {
            return Optional.empty();
        }
        String className = beanType.split("\\$\\$")[0]; // remove sufixos de proxy CGLIB
        int inner = className.indexOf('$');
        if (inner > 0) {
            className = className.substring(0, inner); // classe interna: arquivo da classe externa
        }
        if (!FQCN.matcher(className).matches()) {
            return Optional.empty();
        }
        String relative = className.replace('.', '/') + ".java";
        for (Path root : properties.sourceRoots()) {
            Path base = root.toAbsolutePath().normalize();
            Path file = base.resolve(relative).normalize();
            if (file.startsWith(base) && Files.isRegularFile(file)) {
                return Optional.of(read(file));
            }
        }
        return Optional.empty();
    }

    /**
     * Alternativa quando o atuador não informa o tipo (beans de @Component):
     * por convenção, o bean "catalogWarmupCache" vem da classe CatalogWarmupCache.
     */
    public Optional<String> findByBeanName(String beanName) {
        if (beanName == null || !BEAN_NAME.matcher(beanName).matches()) {
            return Optional.empty();
        }
        String fileName = Character.toUpperCase(beanName.charAt(0)) + beanName.substring(1) + ".java";
        for (Path root : properties.sourceRoots()) {
            Path base = root.toAbsolutePath().normalize();
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (Stream<Path> files = Files.find(base, MAX_DEPTH,
                    (p, attrs) -> attrs.isRegularFile() && p.getFileName().toString().equals(fileName))) {
                Optional<Path> match = files.filter(p -> p.normalize().startsWith(base)).findFirst();
                if (match.isPresent()) {
                    return Optional.of(read(match.get()));
                }
            } catch (IOException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private String read(Path file) {
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            int max = properties.maxSourceChars();
            return text.length() <= max ? text : text.substring(0, max) + "\n// [truncado]";
        } catch (IOException e) {
            return "// fonte ilegível: " + e.getClass().getSimpleName();
        }
    }
}
