package dev.incidentflow.api.exception;

/**
 * Excepción base de las reglas de negocio de IncidentFlow.
 */
public class DomainException extends RuntimeException {

    /**
     * @param message mensaje comprensible para el cliente
     */
    public DomainException(String message) {
        super(message);
    }
}
