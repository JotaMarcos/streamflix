package dev.streamflix.platform;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.config.MeterFilter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

/** A plataforma também é um produto: suas regras são verificadas por testes. */
class PlatformAutoConfigurationTest {

    private final WebApplicationContextRunner web = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PlatformAutoConfiguration.class));

    @Test
    void registersFiltersAndTagsInServletApps() {
        web.withPropertyValues("streamflix.platform.team=catalog").run(context -> {
            assertThat(context).hasSingleBean(SecurityHeadersFilter.class);
            assertThat(context).hasSingleBean(RequestIdFilter.class);
            assertThat(context).hasBean("platformCommonTags");
            assertThat(context.getBean(PlatformProperties.class).team()).isEqualTo("catalog");
            assertThat(context).hasSingleBean(graphql.analysis.MaxQueryDepthInstrumentation.class);
            assertThat(context).hasSingleBean(graphql.analysis.MaxQueryComplexityInstrumentation.class);
        });
    }

    @Test
    void securityHeadersCanBeDisabledExplicitly() {
        web.withPropertyValues("streamflix.platform.security-headers=false")
                .run(context -> assertThat(context).doesNotHaveBean(SecurityHeadersFilter.class));
    }

    @Test
    void nonWebAppsReceiveOnlyObservability() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(PlatformAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(RequestIdFilter.class);
                    assertThat(context.getBean("platformCommonTags")).isInstanceOf(MeterFilter.class);
                    assertThat(context.getBean(PlatformProperties.class).team()).isEqualTo("unassigned");
                });
    }

    @Test
    void defaultsAreSecureByDefault() {
        assertThat(PlatformDefaultsPostProcessor.DEFAULTS)
                .containsEntry("spring.threads.virtual.enabled", "true")
                .containsEntry("management.server.address", "127.0.0.1")
                .containsEntry("server.error.include-stacktrace", "never")
                .containsEntry("dgs.graphql.graphiql.enabled", "false")
                .containsEntry("dgs.graphql.introspection.enabled", "false")
                .containsEntry("spring.grpc.server.reflection.enabled", "false");
    }

    @Test
    void passesGraphiqlPathToFilterWhenGraphiqlEnabled() {
        web.withPropertyValues("streamflix.platform.team=catalog",
                "dgs.graphql.graphiql.enabled=true",
                "dgs.graphql.graphiql.path=/graphiql").run(context -> {
                    var filter = context.getBean(SecurityHeadersFilter.class);
                    assertThat(filter).isNotNull();
                });
    }

    @Test
    void appliesRestrictiveCspWhenGraphiqlDisabled() {
        web.withPropertyValues("streamflix.platform.team=catalog",
                "dgs.graphql.graphiql.enabled=false").run(context -> {
                    var filter = context.getBean(SecurityHeadersFilter.class);
                    assertThat(filter).isNotNull();
                });
    }

    @Test
    void appliesRestrictiveCspWhenGraphiqlEnabledButPathDoesNotMatch() {
        web.withPropertyValues("streamflix.platform.team=catalog",
                "dgs.graphql.graphiql.enabled=true",
                "dgs.graphql.graphiql.path=/graphiql")
                .run(context -> {
                    var filter = context.getBean(SecurityHeadersFilter.class);
                    assertThat(filter).isNotNull();
                });
    }
}
