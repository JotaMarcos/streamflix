package dev.streamflix.platform.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.GraphQLError;
import graphql.Scalars;
import graphql.execution.ExecutionStepInfo;
import graphql.execution.MergedField;
import graphql.execution.ResultPath;
import graphql.language.Field;
import graphql.schema.DataFetchingEnvironment;
import graphql.schema.DataFetchingEnvironmentImpl;

import org.junit.jupiter.api.Test;

import dev.streamflix.platform.validation.InvalidInputException;

/** Contrato de erro: entrada inválida vira BAD_REQUEST; o resto vira mensagem genérica. */
class PlatformExceptionResolverTest {

    private final GraphQlGuardrailsConfiguration.PlatformExceptionResolver resolver =
            new GraphQlGuardrailsConfiguration.PlatformExceptionResolver();

    private final DataFetchingEnvironment env = DataFetchingEnvironmentImpl.newDataFetchingEnvironment()
            .executionStepInfo(ExecutionStepInfo.newExecutionStepInfo()
                    .type(Scalars.GraphQLString).path(ResultPath.rootPath().segment("show")).build())
            .mergedField(MergedField.newMergedField(Field.newField("show").build()).build())
            .build();

    @Test
    void mapsInvalidInputToBadRequestWithField() {
        GraphQLError error = resolver.resolveToSingleError(new InvalidInputException("id", "id inválido."), env);
        assertThat(error.getErrorType().toString()).isEqualTo("BAD_REQUEST");
        assertThat(error.getMessage()).isEqualTo("id inválido.");
        assertThat(error.getExtensions()).containsEntry("field", "id");
    }

    @Test
    void hidesInternalDetailsOfUnexpectedFailures() {
        GraphQLError error = resolver.resolveToSingleError(
                new IllegalStateException("senha do banco: s3cr3t em jdbc:postgresql://10.0.0.5"), env);
        assertThat(error.getErrorType().toString()).isEqualTo("INTERNAL_ERROR");
        assertThat(error.getMessage()).doesNotContain("s3cr3t", "jdbc", "IllegalStateException");
    }
}
