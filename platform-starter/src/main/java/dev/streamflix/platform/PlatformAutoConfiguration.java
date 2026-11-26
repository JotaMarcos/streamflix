package dev.streamflix.platform;

import io.micrometer.core.instrument.config.MeterFilter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import dev.streamflix.platform.graphql.GraphQlGuardrailsConfiguration;

/**
 * Autoconfiguração da plataforma StreamFlix: observabilidade e segurança
 * entram no serviço apenas por declarar a dependência do starter.
 */
@AutoConfiguration
@EnableConfigurationProperties(PlatformProperties.class)
@Import(GraphQlGuardrailsConfiguration.class)
public class PlatformAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "platformCommonTags")
    MeterFilter platformCommonTags(PlatformProperties properties,
            @Value("${spring.application.name:unknown}") String application) {
        return MeterFilter.commonTags(java.util.List.of(
                io.micrometer.core.instrument.Tag.of("application", application),
                io.micrometer.core.instrument.Tag.of("team", properties.team())));
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnClass(name = "jakarta.servlet.Filter")
    static class ServletPlatformConfiguration {

        @Bean
        @ConditionalOnMissingBean
        RequestIdFilter requestIdFilter() {
            return new RequestIdFilter();
        }

        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnProperty(prefix = "streamflix.platform", name = "security-headers",
                havingValue = "true", matchIfMissing = true)
        SecurityHeadersFilter securityHeadersFilter(@Value("${dgs.graphql.graphiql.enabled:false}") boolean graphiqlEnabled,
                @Value("${dgs.graphql.graphiql.path:/graphiql}") String graphiqlPath) {
            return graphiqlEnabled ? new SecurityHeadersFilter(graphiqlPath) : new SecurityHeadersFilter();
        }
    }
}
