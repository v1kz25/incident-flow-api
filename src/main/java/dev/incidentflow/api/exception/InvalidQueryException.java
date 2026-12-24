package dev.incidentflow.api.exception;

/**
 * Parámetros de consulta inválidos.
 */
public class InvalidQueryException extends DomainException {

    /**
     * @param message mensaje comprensible para el cliente
     */
    public InvalidQueryException(String message) {
        super(message);
    }
}
