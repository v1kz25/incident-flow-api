package dev.incidentflow.api.exception;

/**
 * El postmortem no se puede guardar en el estado actual.
 */
public class InvalidPostmortemException extends DomainException {

    /**
     * @param message mensaje comprensible para el cliente
     */
    public InvalidPostmortemException(String message) {
        super(message);
    }
}
