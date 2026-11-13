package dev.streamflix.platform.validation;

import java.util.regex.Pattern;

/**
 * Regras de validação na borda, escritas antes dos testes que as verificam.
 * Estratégia de lista de permissão (allowlist): aceita apenas o formato conhecido.
 */
public final class InputRules {

    /** Identificador de título: "s" seguido de 1 a 6 dígitos. */
    public static final Pattern SHOW_ID = Pattern.compile("s\\d{1,6}");

    /** Texto livre curto: letras (com acentos), dígitos, espaço e hífen. */
    public static final Pattern SAFE_TEXT = Pattern.compile("[\\p{L}\\p{N} \\-]+");

    private InputRules() {}

    public static String requireShowId(String field, String value) {
        if (value == null || !SHOW_ID.matcher(value).matches()) {
            throw new InvalidInputException(field, field + " deve seguir o formato s<número>, por exemplo s1.");
        }
        return value;
    }

    /** Limites inclusivos: min e max são valores válidos; min - 1 e max + 1 são inválidos. */
    public static int requireRange(String field, Integer value, int min, int max) {
        if (value == null || value < min || value > max) {
            throw new InvalidInputException(field, field + " deve estar entre " + min + " e " + max + ".");
        }
        return value;
    }

    /** Texto opcional: nulo é aceito; vazio, longo demais ou com caracteres fora da lista não. */
    public static String optionalText(String field, String value, int maxLength) {
        if (value == null) {
            return null;
        }
        if (value.isBlank() || value.length() > maxLength || !SAFE_TEXT.matcher(value).matches()) {
            throw new InvalidInputException(field,
                    field + " aceita até " + maxLength + " letras, dígitos, espaços ou hífens.");
        }
        return value.strip();
    }
}
