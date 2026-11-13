package dev.streamflix.platform.validation;

/**
 * Entrada que viola uma regra de negócio. A mensagem é segura para o cliente:
 * descreve a regra, nunca detalhes internos (OWASP A04 e A05).
 */
public class InvalidInputException extends IllegalArgumentException {

    private final String field;

    public InvalidInputException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
