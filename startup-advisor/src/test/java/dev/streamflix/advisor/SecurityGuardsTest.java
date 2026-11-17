package dev.streamflix.advisor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SecurityGuardsTest {

    private static final List<String> ALLOWED = List.of("localhost", "127.0.0.1");

    @ParameterizedTest(name = "alvo permitido {0}")
    @ValueSource(strings = {"http://localhost:18081", "https://127.0.0.1:8443"})
    void acceptsAllowlistedTargets(String url) {
        assertThat(TargetGuard.requireAllowed(URI.create(url), ALLOWED)).hasToString(url);
    }

    @ParameterizedTest(name = "SSRF bloqueado {0}")
    @ValueSource(strings = {"http://169.254.169.254/latest/meta-data", "file:///etc/passwd",
            "http://admin:senha@localhost:18081", "http://localhost.evil.com", "gopher://localhost"})
    void rejectsSsrfTargets(String url) {
        assertThatThrownBy(() -> TargetGuard.requireAllowed(URI.create(url), ALLOWED))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void locatesSourceInsideRootAndStripsProxySuffix(@TempDir Path root) throws Exception {
        Path file = root.resolve("dev/acme/Slow.java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "class Slow {}");
        var locator = new SourceLocator(props(root));

        assertThat(locator.find("dev.acme.Slow$$SpringCGLIB$$0")).contains("class Slow {}");
        assertThat(locator.find("dev.acme.Slow$Inner")).contains("class Slow {}");
    }

    @ParameterizedTest(name = "path traversal bloqueado [{0}]")
    @ValueSource(strings = {"../../etc/passwd", "..", "dev/acme/Slow", "dev.acme.Slow;rm", ""})
    void rejectsTraversalAndMalformedNames(String name, @TempDir Path root) {
        assertThat(new SourceLocator(props(root)).find(name)).isEmpty();
    }

    @Test
    void fallsBackToBeanNameConventionWhenTypeIsMissing(@TempDir Path root) throws Exception {
        Path file = root.resolve("dev/acme/CatalogWarmupCache.java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "class CatalogWarmupCache {}");
        var locator = new SourceLocator(props(root));

        assertThat(locator.findByBeanName("catalogWarmupCache")).contains("class CatalogWarmupCache {}");
        assertThat(locator.findByBeanName("../catalogWarmupCache")).isEmpty();
        assertThat(locator.findByBeanName("unknownBean")).isEmpty();
    }

    @Test
    void truncatesLargeSources(@TempDir Path root) throws Exception {
        Path file = root.resolve("Big.java");
        Files.writeString(file, "x".repeat(5000));
        assertThat(new SourceLocator(props(root)).find("Big")).hasValueSatisfying(s -> assertThat(s).endsWith("[truncado]"));
    }

    @Test
    void failsFastOnInvalidConfiguration() {
        assertThatThrownBy(() -> new AdvisorProperties(URI.create("http://localhost"), null, null, 0, 1000, null))
                .hasMessageContaining("top-beans");
        assertThatThrownBy(() -> new AdvisorProperties(URI.create("http://localhost"), null, null, 11, 1000, null))
                .hasMessageContaining("top-beans");
        assertThatThrownBy(() -> new AdvisorProperties(null, null, null, 3, 1000, null))
                .hasMessageContaining("target");
    }

    private static AdvisorProperties props(Path root) {
        return new AdvisorProperties(URI.create("http://localhost"), null, List.of(root), 3, 1000, null);
    }
}
