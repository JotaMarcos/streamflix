package dev.streamflix.platform.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.schema.DataFetchingEnvironment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;

import dev.streamflix.platform.validation.InvalidInputException;

/**
 * Proteções de todo serviço GraphQL da plataforma:
 * limite de profundidade e de complexidade contra consultas abusivas (OWASP API4)
 * e tradução de exceções sem vazar detalhes internos.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = {"graphql.GraphQL", "org.springframework.graphql.execution.DataFetcherExceptionResolver"})
public class GraphQlGuardrailsConfiguration {

    @Bean
    MaxQueryDepthInstrumentation maxQueryDepth(@Value("${streamflix.platform.graphql.max-depth:10}") int maxDepth) {
        return new MaxQueryDepthInstrumentation(maxDepth);
    }

    @Bean
    MaxQueryComplexityInstrumentation maxQueryComplexity(
            @Value("${streamflix.platform.graphql.max-complexity:200}") int maxComplexity) {
        return new MaxQueryComplexityInstrumentation(maxComplexity);
    }

    @Bean
    DataFetcherExceptionResolverAdapter platformExceptionResolver() {
        return new PlatformExceptionResolver();
    }

    static class PlatformExceptionResolver extends DataFetcherExceptionResolverAdapter {

        private static final Logger log = LoggerFactory.getLogger(PlatformExceptionResolver.class);

        @Override
        protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
            if (ex instanceof InvalidInputException invalid) {
                return GraphqlErrorBuilder.newError(env)
                        .errorType(ErrorType.BAD_REQUEST)
                        .message(invalid.getMessage())
                        .extensions(java.util.Map.of("field", invalid.field()))
                        .build();
            }
            // Detalhe completo só no log do servidor; o cliente recebe mensagem genérica.
            log.error("Falha inesperada em {}", env.getExecutionStepInfo().getPath(), ex);
            return GraphqlErrorBuilder.newError(env)
                    .errorType(ErrorType.INTERNAL_ERROR)
                    .message("Erro interno. Informe o X-Request-Id ao suporte.")
                    .build();
        }
    }
}
