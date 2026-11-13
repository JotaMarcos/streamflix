package dev.streamflix.platform.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Casos derivados por partição de equivalência e valor-limite.
 * Classes inválidas são testadas uma de cada vez, para que um erro não mascare o outro.
 */
class InputRulesTest {

    // Regra RN-01: limite de paginação entre 1 e 20 (inclusivo).
    @ParameterizedTest(name = "CT-0{index}: limite válido {0}")
    @ValueSource(ints = {1, 2, 19, 20})
    void acceptsLimitsInsideAndOnTheBoundaries(int value) {
        assertThat(InputRules.requireRange("limit", value, 1, 20)).isEqualTo(value);
    }

    @ParameterizedTest(name = "limite inválido {0}")
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 21, Integer.MAX_VALUE})
    void rejectsLimitsOutsideTheBoundaries(int value) {
        assertThatThrownBy(() -> InputRules.requireRange("limit", value, 1, 20))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("limit deve estar entre 1 e 20.");
    }

    @Test
    void rejectsMissingLimit() {
        assertThatThrownBy(() -> InputRules.requireRange("limit", null, 1, 20))
                .isInstanceOf(InvalidInputException.class);
    }

    // Regra RN-02: identificador "s" + 1 a 6 dígitos.
    @ParameterizedTest(name = "id válido {0}")
    @ValueSource(strings = {"s1", "s0", "s999999"})
    void acceptsWellFormedIds(String id) {
        assertThat(InputRules.requireShowId("id", id)).isEqualTo(id);
    }

    @ParameterizedTest(name = "id inválido [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"s", "s1234567", "S1", "x1", "s1 ", "s-1", "s1' OR '1'='1", "../s1"})
    void rejectsMalformedIds(String id) {
        assertThatThrownBy(() -> InputRules.requireShowId("id", id))
                .isInstanceOf(InvalidInputException.class)
                .extracting(e -> ((InvalidInputException) e).field()).isEqualTo("id");
    }

    // Regra RN-03: texto opcional de até 40 caracteres seguros.
    @Test
    void acceptsNullAsAbsentOptionalText() {
        assertThat(InputRules.optionalText("genre", null, 40)).isNull();
    }

    @ParameterizedTest(name = "texto válido [{0}]")
    @ValueSource(strings = {"Drama", "Ficção científica", "Sci-Fi 2"})
    void acceptsSafeText(String text) {
        assertThat(InputRules.optionalText("genre", text, 40)).isEqualTo(text);
    }

    @Test
    void acceptsTextExactlyAtMaxLength() {
        String forty = "a".repeat(40);
        assertThat(InputRules.optionalText("genre", forty, 40)).isEqualTo(forty);
    }

    @ParameterizedTest(name = "texto inválido [{0}]")
    @ValueSource(strings = {"", "   ", "<script>", "Drama;DROP", "a\r\nInjected: 1"})
    void rejectsUnsafeText(String text) {
        assertThatThrownBy(() -> InputRules.optionalText("genre", text, 40))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void rejectsTextOneAboveMaxLength() {
        assertThatThrownBy(() -> InputRules.optionalText("genre", "a".repeat(41), 40))
                .isInstanceOf(InvalidInputException.class);
    }
}
